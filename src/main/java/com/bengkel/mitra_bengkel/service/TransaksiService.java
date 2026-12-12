package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.transaksi.CreateTransaksiRequest;
import com.bengkel.mitra_bengkel.dto.transaksi.UpdateTransaksiRequest;
import com.bengkel.mitra_bengkel.dto.transaksi.UpdateStatusServisRequest;
import com.bengkel.mitra_bengkel.dto.transaksi.TransaksiResponse;
import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.event.ReportRecomputeEvent;
import com.bengkel.mitra_bengkel.repository.*;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TransaksiService {

    private static final Logger log = LoggerFactory.getLogger(TransaksiService.class);

    private final TransaksiRepository transaksiRepository;
    private final PelangganRepository pelangganRepository;
    private final KendaraanRepository kendaraanRepository;
    private final LayananRepository layananRepository;
    private final LayananCabangService layananCabangService;
    private final MekanikRepository mekanikRepository;
    private final TransaksiLayananMekanikRepository transaksiLayananMekanikRepository;
    private final BarangRepository barangRepository;
    private final TransaksiBarangRepository transaksiBarangRepository;
    private final MasterDataService masterDataService;
    private final NomorTransaksiService nomorTransaksiService;
    private final CabangRepository cabangRepository;
    private final StokService stokService;
    private final BarangStokService barangStokService;
    private final ApplicationEventPublisher eventPublisher;
    private final PembayaranService pembayaranService;
    private final NotificationService notificationService;

    private void publishReportEvent(Long perusahaanId, Long cabangId, LocalDate... dates) {
        if (perusahaanId == null || dates == null) return;
        eventPublisher.publishEvent(ReportRecomputeEvent.of(perusahaanId, cabangId, dates));
    }

    /**
     * Mengisi data reminder servis pada baris TransaksiBarang berdasarkan konfigurasi
     * master barang. Hanya berlaku untuk barang dengan is_reminder = true.
     * km_reminder dihitung dari km servis + interval_km, tanggal_reminder dari
     * tanggal servis + interval_bulan. Record OPEN lama untuk kombinasi
     * kendaraan + barang yang sama ditutup menjadi DONE (penggantian berikutnya).
     */
    private void applyReminder(TransaksiBarang tb, Barang barang, Transaksi transaksi,
            Long perusahaanId, Long cabangId) {
        if (!Boolean.TRUE.equals(barang.getIsReminder())) {
            return;
        }
        Kendaraan kendaraan = transaksi.getKendaraan();
        tb.setKendaraan(kendaraan);
        tb.setPelanggan(transaksi.getPelanggan());

        Integer kmServis = transaksi.getKmServis();
        tb.setKmService(kmServis);
        if (barang.getIntervalKm() != null && kmServis != null) {
            tb.setKmReminder(kmServis + barang.getIntervalKm());
        }

        LocalDate tanggalService = transaksi.getTanggalServis() != null
                ? transaksi.getTanggalServis().toLocalDate()
                : LocalDate.now();
        tb.setTanggalService(tanggalService);
        if (barang.getIntervalBulan() != null) {
            tb.setTanggalReminder(tanggalService.plusMonths(barang.getIntervalBulan()));
        }

        // Reminder hanya aktif (OPEN) jika transaksi sudah lunas.
        // Jika belum lunas, reminder belum diaktifkan dan tidak menutup reminder lama.
        if (!"lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            return;
        }

        tb.setStatusReminder("OPEN");

        // Tutup reminder OPEN lama untuk kombinasi kendaraan + barang yang sama.
        if (kendaraan != null) {
            closeOldReminders(kendaraan.getId(), barang.getId(), null, perusahaanId, cabangId);
        }
    }

    /**
     * Menutup reminder OPEN lama untuk kombinasi kendaraan + barang yang sama menjadi
     * DONE (digantikan reminder baru). {@code excludeTbId} dilewati agar reminder yang
     * baru saja diaktifkan tidak ikut tertutup.
     */
    private void closeOldReminders(Long kendaraanId, Long barangId, Long excludeTbId,
            Long perusahaanId, Long cabangId) {
        List<TransaksiBarang> openRecords = transaksiBarangRepository
                .findByKendaraan_IdAndBarang_IdAndStatusReminderAndPerusahaan_IdAndCabang_Id(
                        kendaraanId, barangId, "OPEN", perusahaanId, cabangId);
        boolean changed = false;
        for (TransaksiBarang old : openRecords) {
            if (excludeTbId != null && excludeTbId.equals(old.getId())) {
                continue;
            }
            old.setStatusReminder("DONE");
            changed = true;
        }
        if (changed) {
            transaksiBarangRepository.saveAll(openRecords);
        }
    }

    /**
     * Mengaktifkan reminder (OPEN) untuk seluruh baris TransaksiBarang pada transaksi
     * yang baru saja dilunasi. Dipakai pada jalur pelunasan ketika request update tidak
     * mengirim ulang daftar barang sehingga {@link #applyReminder} tidak terpanggil.
     * Idempotent: baris yang sudah OPEN dilewati, dan data reminder yang belum terisi
     * dilengkapi dari konfigurasi master barang.
     */
    private void activateReminders(Transaksi transaksi, Long perusahaanId, Long cabangId) {
        Kendaraan kendaraan = transaksi.getKendaraan();
        for (TransaksiBarang tb : transaksi.getTransaksiBarangList()) {
            Barang barang = tb.getBarang();
            if (barang == null || !Boolean.TRUE.equals(barang.getIsReminder())) {
                continue;
            }
            if ("OPEN".equalsIgnoreCase(tb.getStatusReminder())) {
                continue; // sudah aktif, jangan diproses ulang
            }

            // Lengkapi data reminder bila belum terisi (mis. dibuat saat belum lunas).
            if (tb.getKendaraan() == null) {
                tb.setKendaraan(kendaraan);
            }
            if (tb.getPelanggan() == null) {
                tb.setPelanggan(transaksi.getPelanggan());
            }
            Integer kmServis = transaksi.getKmServis();
            if (tb.getKmService() == null) {
                tb.setKmService(kmServis);
            }
            if (tb.getKmReminder() == null && barang.getIntervalKm() != null && kmServis != null) {
                tb.setKmReminder(kmServis + barang.getIntervalKm());
            }
            LocalDate tanggalService = transaksi.getTanggalServis() != null
                    ? transaksi.getTanggalServis().toLocalDate()
                    : LocalDate.now();
            if (tb.getTanggalService() == null) {
                tb.setTanggalService(tanggalService);
            }
            if (tb.getTanggalReminder() == null && barang.getIntervalBulan() != null) {
                tb.setTanggalReminder(tanggalService.plusMonths(barang.getIntervalBulan()));
            }

            tb.setStatusReminder("OPEN");

            // Tutup reminder OPEN lama, kecuali baris ini sendiri.
            if (kendaraan != null) {
                closeOldReminders(kendaraan.getId(), barang.getId(), tb.getId(), perusahaanId, cabangId);
            }
        }
    }

    // ───────────── READ ALL ─────────────

    public PaginationResponse<TransaksiResponse> getAllTransaksiWithPagination(
            int page, int perPage, String search, String status,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId, String statusPembayaran) {

        log.info(
                "Mengambil transaksi - page:{}, perPage:{}, search:{}, status:{}, startDate:{}, endDate:{}, statusPembayaran:{}",
                page,
                perPage, search, status, startDate, endDate, statusPembayaran);

        if (status != null && status.trim().isEmpty())
            status = null;

        if (statusPembayaran != null && statusPembayaran.trim().isEmpty())
            statusPembayaran = null;

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        if (startDate != null && !startDate.trim().isEmpty()) {
            startDateTime = LocalDate.parse(startDate).atStartOfDay();
        }

        if (endDate != null && !endDate.trim().isEmpty()) {
            endDateTime = LocalDate.parse(endDate).atTime(23, 59, 59, 999999999);
        }

        String searchPattern = null;
        if (search != null && !search.trim().isEmpty()) {
            searchPattern = "%" + search.toLowerCase() + "%";
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<Transaksi> transaksiPage = transaksiRepository.findAllWithPagination(
                perusahaanId, cabangId, searchPattern, status, statusPembayaran, startDateTime,
                endDateTime, pageable);

        List<TransaksiResponse> data = transaksiPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<TransaksiResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(transaksiPage.getTotalElements())
                .totalPages(transaksiPage.getTotalPages())
                .hasNext(transaksiPage.hasNext())
                .hasPrevious(transaksiPage.hasPrevious())
                .build();
    }

    // ───────────── READ BY ID ─────────────

    public TransaksiResponse getTransaksiById(Long id, Long perusahaanId) {
        Transaksi transaksi = transaksiRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));
        if (!transaksi.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Transaksi tidak ditemukan");
        }
        return mapToResponse(transaksi);
    }

    // ───────────── SAVE ─────────────

    public TransaksiResponse saveTransaksi(CreateTransaksiRequest request, Long perusahaanId, Long cabangId) {
        log.info("Menyimpan transaksi baru untuk pelanggan: {}", request.getPelangganId());
        Long userId = JwtContext.getCurrentUserId();

        Pelanggan pelanggan = pelangganRepository.findById(request.getPelangganId().intValue())
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        Kendaraan kendaraan = kendaraanRepository.findById(request.getKendaraanId())
                .orElseThrow(() -> new ResourceNotFoundException("Kendaraan tidak ditemukan"));

        // Validasi kendaraan milik pelanggan yang dipilih
        if (kendaraan.getPelanggan() == null
                || !kendaraan.getPelanggan().getId().equals(pelanggan.getId())) {
            throw new BusinessException("Kendaraan tidak terdaftar untuk pelanggan ini");
        }

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);

        Transaksi transaksi = new Transaksi();
        transaksi.setPelanggan(pelanggan);
        transaksi.setKendaraan(kendaraan);
        transaksi.setTanggalServis(LocalDateTime.now());
        transaksi.setMetodeBayar(request.getMetodeBayar() != null ? request.getMetodeBayar() : "tunai");
        transaksi.setNominalDiterima(
                request.getNominalDiterima() != null ? request.getNominalDiterima() : BigDecimal.ZERO);
        transaksi.setStatusServis(request.getStatusServis() != null ? request.getStatusServis() : "draft");
        transaksi.setStatusPembayaran(
                request.getStatusPembayaran() != null ? request.getStatusPembayaran() : "belum_lunas");
        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            transaksi.setTanggalBayar(LocalDateTime.now());
        }
        transaksi.setKeterangan(request.getKeterangan());
        transaksi.setKmServis(request.getKmServis());
        transaksi.setKeluhan(request.getKeluhan());
        transaksi.setPerusahaan(perusahaan);
        transaksi.setCabang(cabang);
        transaksi.setCreatedBy(userId);

        // Update KM terakhir kendaraan dari KM servis yang diinput (diperbolehkan walau lebih kecil)
        if (request.getKmServis() != null) {
            kendaraan.setKilometerTerakhir(request.getKmServis());
            kendaraanRepository.save(kendaraan);
        }

        BigDecimal subtotalLayanan = BigDecimal.ZERO;
        List<TransaksiLayanan> layananList = new ArrayList<>();

        for (CreateTransaksiRequest.CreateTransaksiLayananItem item : request.getLayanan()) {
            boolean isManual = "manual".equalsIgnoreCase(item.getType());

            TransaksiLayanan tl = new TransaksiLayanan();
            tl.setTransaksi(transaksi);
            assignMekaniks(tl, item, perusahaanId);
            tl.setKeterangan(item.getKeterangan());
            tl.setCreatedBy(userId);
            tl.setPerusahaan(perusahaan);
            tl.setCabang(cabang);

            if (isManual) {
                // ── Mode MANUAL: nama & harga bebas ditentukan user ──
                if (item.getNamaLayanan() == null || item.getNamaLayanan().isBlank()) {
                    throw new BusinessException("namaLayanan wajib diisi untuk layanan manual");
                }
                if (item.getHarga() == null || item.getHarga().compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException("harga wajib diisi dan tidak boleh negatif untuk layanan manual");
                }
                tl.setLayanan(null);
                tl.setNamaLayananSnapshot(item.getNamaLayanan());
                tl.setHargaLayananSnapshot(item.getHarga());
                tl.setDurasiLayananSnapshot(item.getDurasi() != null ? item.getDurasi() : 0);
                subtotalLayanan = subtotalLayanan.add(item.getHarga());
            } else {
                // ── Mode MASTER: ambil dari data layanan terdaftar ──
                if (item.getLayananId() == null) {
                    throw new BusinessException("layananId wajib diisi untuk layanan bertipe master");
                }
                Layanan layanan = layananRepository.findByIdAndPerusahaanId(item.getLayananId(), perusahaanId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Layanan dengan ID " + item.getLayananId() + " tidak ditemukan"));
                BigDecimal hargaMaster = layananCabangService.resolveHarga(layanan, cabangId);
                Integer durasiMaster = layananCabangService.resolveDurasi(layanan, cabangId);
                String namaMaster = layananCabangService.resolveNama(layanan, cabangId);
                // Gunakan harga override request jika diisi, jika tidak pakai harga efektif cabang
                BigDecimal hargaEfektif = (item.getHarga() != null && item.getHarga().compareTo(BigDecimal.ZERO) >= 0)
                        ? item.getHarga()
                        : hargaMaster;
                Integer durasiEfektif = item.getDurasi() != null ? item.getDurasi() : durasiMaster;
                tl.setLayanan(layanan);
                tl.setNamaLayananSnapshot(namaMaster);
                tl.setHargaLayananSnapshot(hargaEfektif);
                tl.setDurasiLayananSnapshot(durasiEfektif);
                subtotalLayanan = subtotalLayanan.add(hargaEfektif);
            }

            layananList.add(tl);
        }
        transaksi.setSubtotalLayanan(subtotalLayanan);
        transaksi.getTransaksiLayananList().addAll(layananList);

        BigDecimal subtotalBarang = BigDecimal.ZERO;
        List<TransaksiBarang> barangList = new ArrayList<>();

        if (request.getBarang() != null) {
            for (CreateTransaksiRequest.CreateTransaksiBarangItem item : request.getBarang()) {
                Barang barang = barangRepository
                        .findByIdAndPerusahaanId(item.getBarangId(), perusahaanId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Barang dengan ID " + item.getBarangId() + " tidak ditemukan"));

                BigDecimal hargaJual = barangStokService.resolveHargaJual(barang, cabangId);
                BigDecimal hargaBeli = barangStokService.resolveHargaBeli(barang, cabangId);
                BigDecimal harga = hargaJual != null ? hargaJual : BigDecimal.ZERO;
                BigDecimal itemSubtotal = harga.multiply(BigDecimal.valueOf(item.getJumlah()));

                TransaksiBarang tb = new TransaksiBarang();
                tb.setTransaksi(transaksi);
                tb.setBarang(barang);
                tb.setNamaBarang(barangStokService.resolveNama(barang, cabangId));
                tb.setNamaBarangSnapshot(barangStokService.resolveNama(barang, cabangId));
                tb.setHargaBarangSnapshot(harga);
                tb.setHargaBeliBarangSnapshot(hargaBeli != null ? hargaBeli : BigDecimal.ZERO);
                tb.setKodeBarang(barang.getKodeBarang());
                tb.setJumlah(item.getJumlah());
                tb.setSatuan(barang.getSatuan() != null ? barang.getSatuan().getNamaSatuan() : null);
                tb.setCreatedBy(userId);
                tb.setPerusahaan(perusahaan);
                tb.setCabang(cabang);

                applyReminder(tb, barang, transaksi, perusahaanId, cabangId);

                subtotalBarang = subtotalBarang.add(itemSubtotal);
                barangList.add(tb);
            }
        }
        transaksi.setSubtotalBarang(subtotalBarang);
        transaksi.getTransaksiBarangList().addAll(barangList);

        // ── Diskon ──
        BigDecimal diskonPersen = BigDecimal.ZERO;
        BigDecimal diskonAmount = BigDecimal.ZERO;
        if (request.getDiskonPersen() != null && request.getDiskonPersen().compareTo(BigDecimal.ZERO) > 0) {
            diskonPersen = request.getDiskonPersen();
            diskonAmount = subtotalLayanan.add(subtotalBarang)
                    .multiply(diskonPersen).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else if (request.getDiskon() != null) {
            diskonAmount = request.getDiskon();
        }
        transaksi.setDiskonPersen(diskonPersen);
        transaksi.setDiskon(diskonAmount);

        // ── Pajak dari MasterData ──
        BigDecimal pajakPersen = fetchMasterDataValue(perusahaanId, "pajak");
        BigDecimal nominalPromo = transaksi.getNominalPromo() != null ? transaksi.getNominalPromo() : BigDecimal.ZERO;
        BigDecimal baseAmount = subtotalLayanan.add(subtotalBarang).subtract(diskonAmount).subtract(nominalPromo);
        BigDecimal nilaiPajak = baseAmount.multiply(pajakPersen).divide(BigDecimal.valueOf(100), 2,
                RoundingMode.HALF_UP);
        transaksi.setPajakPersen(pajakPersen);
        transaksi.setNilaiPajak(nilaiPajak);

        // ── Fee Platform dari MasterData ──
        BigDecimal feePlatform = fetchMasterDataValue(perusahaanId, "fee_platform");
        transaksi.setFeePlatform(feePlatform);

        // ── Total Biaya ──
        BigDecimal totalBiaya = baseAmount.add(nilaiPajak).add(feePlatform);
        transaksi.setTotalBiaya(totalBiaya);

        // ── Pembulatan ke atas kelipatan 100 ──
        BigDecimal finalTotalBiaya = totalBiaya
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(100));
        BigDecimal pembulatan = finalTotalBiaya.subtract(totalBiaya);
        transaksi.setFinalTotalBiaya(finalTotalBiaya);
        transaksi.setPembulatan(pembulatan);

        // ── Validasi Nominal Diterima jika lunas ──
        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            if (transaksi.getNominalDiterima() == null
                    || transaksi.getNominalDiterima().compareTo(finalTotalBiaya) < 0) {
                throw new BusinessException(
                        "pembayaran kurang, Total Rp. " + finalTotalBiaya + " Kekurangan Rp. "
                                + finalTotalBiaya.subtract(transaksi.getNominalDiterima()));
            }
        }

        // ── Kembalian — dibulatkan ke bawah kelipatan 100 ──
        BigDecimal nominalDiterima = transaksi.getNominalDiterima();
        BigDecimal selisih = nominalDiterima.subtract(finalTotalBiaya);
        BigDecimal kembalian = selisih.compareTo(BigDecimal.ZERO) > 0
                ? selisih.divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR).multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;
        transaksi.setKembalian(kembalian);

        // ── Generate Kode Transaksi ──
        Cabang cabangEntity = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        String kodeTransaksi = nomorTransaksiService.generateKode(perusahaanId, cabangId, "TR",
                cabangEntity.getKodeCabang());
        transaksi.setKodeTransaksi(kodeTransaksi);

        Transaksi savedTransaksi = transaksiRepository.save(transaksi);

        // ── Kurangi stok & increment counterServis jika lunas ──
        if ("lunas".equalsIgnoreCase(savedTransaksi.getStatusPembayaran())) {
            processStockForTransaksi(savedTransaksi, "PENGURANGAN_SERVIS", userId, perusahaanId, cabangId);
            // Catat pembayaran ke payment engine → mutasi kas/rekening.
            postPembayaranServis(savedTransaksi, request.getAkunKasId(), perusahaanId, cabangId);
            notificationService.notifyTransaksiLunas(savedTransaksi);
            // Increment counter servis kendaraan
            Kendaraan k = savedTransaksi.getKendaraan();
            if (k != null) {
                k.setCounterServis(k.getCounterServis() != null ? k.getCounterServis() + 1 : 1);
                kendaraanRepository.save(k);
                log.info("Counter servis kendaraan ID: {} diincrement menjadi {}", k.getId(), k.getCounterServis());
            }
        }

        publishReportEvent(perusahaanId, cabangId,
                savedTransaksi.getTanggalServis() != null ? savedTransaksi.getTanggalServis().toLocalDate() : null);
        return mapToResponse(savedTransaksi);
    }

    // ───────────── UPDATE ─────────────

    public TransaksiResponse updateTransaksi(Long id, UpdateTransaksiRequest request, Long perusahaanId,
            Long cabangId) {
        log.info("Mengupdate transaksi ID: {}", id);
        Long userId = JwtContext.getCurrentUserId();

        Transaksi transaksi = transaksiRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if (!transaksi.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Transaksi tidak ditemukan");
        }

        LocalDate oldTanggalServis = transaksi.getTanggalServis() != null
                ? transaksi.getTanggalServis().toLocalDate() : null;

        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            throw new BusinessException("Transaksi yang sudah lunas tidak dapat diubah");
        }

        // Validasi jika status servis sudah selesai
        if ("selesai".equalsIgnoreCase(transaksi.getStatusServis())) {
            // 1. Tidak boleh mengubah status servis dari selesai ke lainnya
            if (request.getStatusServis() != null && !"selesai".equalsIgnoreCase(request.getStatusServis())) {
                throw new BusinessException("Status servis yang sudah selesai tidak boleh diubah");
            }
            // 2. Tidak boleh mengubah status pembayaran menjadi batal jika servis sudah
            // selesai
            if ("batal".equalsIgnoreCase(request.getStatusPembayaran())) {
                throw new BusinessException("Status pembayaran tidak dapat dibatalkan karena servis sudah selesai");
            }
        }
        // Validasi jika status servis sudah proses
        if ("proses".equalsIgnoreCase(transaksi.getStatusServis())) {
            // 1. Tidak boleh mengubah status servis dari proses ke draft
            if ("draft".equalsIgnoreCase(request.getStatusServis())) {
                throw new BusinessException(
                        "Transaksi yang sudah dalam proses tidak dapat diubah menjadi draft, hanya boleh ke batal!");
            }
        }

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);

        if (request.getPelangganId() != null) {
            //
            Pelanggan pelanggan = pelangganRepository.findById(request.getPelangganId().intValue())
                    .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));
            transaksi.setPelanggan(pelanggan);
        }
        if (request.getKendaraanId() != null) {
            Kendaraan kendaraan = kendaraanRepository.findById(request.getKendaraanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Kendaraan tidak ditemukan"));
            // Validasi kendaraan milik pelanggan yang aktif di transaksi ini
            Pelanggan pelangganAktif = transaksi.getPelanggan();
            if (kendaraan.getPelanggan() == null
                    || !kendaraan.getPelanggan().getId().equals(pelangganAktif.getId())) {
                throw new BusinessException("Kendaraan tidak terdaftar untuk pelanggan ini");
            }
            transaksi.setKendaraan(kendaraan);
        }
        if (request.getMetodeBayar() != null)
            transaksi.setMetodeBayar(request.getMetodeBayar());
        if (request.getNominalDiterima() != null)
            transaksi.setNominalDiterima(request.getNominalDiterima());
        if (request.getStatusServis() != null)
            transaksi.setStatusServis(request.getStatusServis());
        if (request.getStatusPembayaran() != null) {
            // Jika status pembayaran diubah menjadi lunas, statusServis wajib selesai
            if ("lunas".equalsIgnoreCase(request.getStatusPembayaran())) {
                String statusServisAktif = request.getStatusServis() != null
                        ? request.getStatusServis()
                        : transaksi.getStatusServis();
                if (!"selesai".equalsIgnoreCase(statusServisAktif)) {
                    throw new BusinessException(
                            "Status pembayaran tidak dapat diubah menjadi lunas sebelum status servis selesai");
                }
                if (transaksi.getTanggalBayar() == null) {
                    transaksi.setTanggalBayar(LocalDateTime.now());
                }
            }
            transaksi.setStatusPembayaran(request.getStatusPembayaran());
        }
        if (request.getKeterangan() != null)
            transaksi.setKeterangan(request.getKeterangan());
        if (request.getKmServis() != null) {
            transaksi.setKmServis(request.getKmServis());
            // Update KM terakhir kendaraan (diperbolehkan walau lebih kecil)
            Kendaraan kendaraanAktif = transaksi.getKendaraan();
            if (kendaraanAktif != null) {
                kendaraanAktif.setKilometerTerakhir(request.getKmServis());
                kendaraanRepository.save(kendaraanAktif);
            }
        }
        if (request.getKeluhan() != null)
            transaksi.setKeluhan(request.getKeluhan());
        transaksi.setUpdatedAt(LocalDateTime.now());
        transaksi.setUpdatedBy(userId);

        if (request.getLayanan() != null && !request.getLayanan().isEmpty()) {
            transaksi.getTransaksiLayananList().clear();
            BigDecimal subtotalLayanan = BigDecimal.ZERO;
            for (CreateTransaksiRequest.CreateTransaksiLayananItem item : request.getLayanan()) {
                boolean isManual = "manual".equalsIgnoreCase(item.getType());

                TransaksiLayanan tl = new TransaksiLayanan();
                tl.setTransaksi(transaksi);
                assignMekaniks(tl, item, perusahaanId);
                tl.setKeterangan(item.getKeterangan());
                tl.setCreatedBy(userId);
                tl.setUpdatedBy(userId);
                tl.setPerusahaan(perusahaan);
                tl.setCabang(cabang);

                if (isManual) {
                    // ── Mode MANUAL: nama & harga bebas ditentukan user ──
                    if (item.getNamaLayanan() == null || item.getNamaLayanan().isBlank()) {
                        throw new BusinessException("namaLayanan wajib diisi untuk layanan manual");
                    }
                    if (item.getHarga() == null || item.getHarga().compareTo(BigDecimal.ZERO) < 0) {
                        throw new BusinessException("harga wajib diisi dan tidak boleh negatif untuk layanan manual");
                    }
                    tl.setLayanan(null);
                    tl.setNamaLayananSnapshot(item.getNamaLayanan());
                    tl.setHargaLayananSnapshot(item.getHarga());
                    tl.setDurasiLayananSnapshot(item.getDurasi() != null ? item.getDurasi() : 0);
                    subtotalLayanan = subtotalLayanan.add(item.getHarga());
                } else {
                    // ── Mode MASTER: ambil dari data layanan terdaftar ──
                    if (item.getLayananId() == null) {
                        throw new BusinessException("layananId wajib diisi untuk layanan bertipe master");
                    }
                    Layanan layanan = layananRepository.findByIdAndPerusahaanId(item.getLayananId(), perusahaanId)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Layanan dengan ID " + item.getLayananId() + " tidak ditemukan"));
                    BigDecimal hargaMaster = layananCabangService.resolveHarga(layanan, cabangId);
                    Integer durasiMaster = layananCabangService.resolveDurasi(layanan, cabangId);
                    String namaMaster = layananCabangService.resolveNama(layanan, cabangId);
                    BigDecimal hargaEfektif = (item.getHarga() != null && item.getHarga().compareTo(BigDecimal.ZERO) >= 0)
                            ? item.getHarga()
                            : hargaMaster;
                    Integer durasiEfektif = item.getDurasi() != null ? item.getDurasi() : durasiMaster;
                    tl.setLayanan(layanan);
                    tl.setNamaLayananSnapshot(namaMaster);
                    tl.setHargaLayananSnapshot(hargaEfektif);
                    tl.setDurasiLayananSnapshot(durasiEfektif);
                    subtotalLayanan = subtotalLayanan.add(hargaEfektif);
                }

                transaksi.getTransaksiLayananList().add(tl);
            }
            transaksi.setSubtotalLayanan(subtotalLayanan);
        }

        if (request.getBarang() != null) {
            transaksi.getTransaksiBarangList().clear();
            BigDecimal subtotalBarang = BigDecimal.ZERO;
            for (CreateTransaksiRequest.CreateTransaksiBarangItem item : request.getBarang()) {
                Barang barang = barangRepository
                        .findByIdAndPerusahaanId(item.getBarangId(), perusahaanId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Barang dengan ID " + item.getBarangId() + " tidak ditemukan"));

                BigDecimal hargaJual = barangStokService.resolveHargaJual(barang, cabangId);
                BigDecimal hargaBeli = barangStokService.resolveHargaBeli(barang, cabangId);
                BigDecimal harga = hargaJual != null ? hargaJual : BigDecimal.ZERO;
                BigDecimal itemSubtotal = harga.multiply(BigDecimal.valueOf(item.getJumlah()));

                TransaksiBarang tb = new TransaksiBarang();
                tb.setTransaksi(transaksi);
                tb.setBarang(barang);
                tb.setNamaBarang(barangStokService.resolveNama(barang, cabangId));
                tb.setNamaBarangSnapshot(barangStokService.resolveNama(barang, cabangId));
                tb.setHargaBarangSnapshot(harga);
                tb.setHargaBeliBarangSnapshot(hargaBeli != null ? hargaBeli : BigDecimal.ZERO);
                tb.setKodeBarang(barang.getKodeBarang());
                tb.setJumlah(item.getJumlah());
                tb.setSatuan(barang.getSatuan() != null ? barang.getSatuan().getNamaSatuan() : null);
                tb.setCreatedBy(userId);
                tb.setUpdatedBy(userId);
                tb.setPerusahaan(perusahaan);
                tb.setCabang(cabang);

                applyReminder(tb, barang, transaksi, perusahaanId, cabangId);

                subtotalBarang = subtotalBarang.add(itemSubtotal);
                transaksi.getTransaksiBarangList().add(tb);
            }
            transaksi.setSubtotalBarang(subtotalBarang);
        }

        // ── Recalculate ──
        BigDecimal subtotalLayanan = transaksi.getSubtotalLayanan() != null ? transaksi.getSubtotalLayanan()
                : BigDecimal.ZERO;
        BigDecimal subtotalBarang = transaksi.getSubtotalBarang() != null ? transaksi.getSubtotalBarang()
                : BigDecimal.ZERO;

        BigDecimal diskonPersen = BigDecimal.ZERO;
        BigDecimal diskonAmount = BigDecimal.ZERO;
        if (request.getDiskonPersen() != null && request.getDiskonPersen().compareTo(BigDecimal.ZERO) > 0) {
            diskonPersen = request.getDiskonPersen();
            diskonAmount = subtotalLayanan.add(subtotalBarang)
                    .multiply(diskonPersen).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else if (request.getDiskon() != null) {
            diskonAmount = request.getDiskon();
        } else {
            diskonPersen = transaksi.getDiskonPersen() != null ? transaksi.getDiskonPersen() : BigDecimal.ZERO;
            diskonAmount = transaksi.getDiskon() != null ? transaksi.getDiskon() : BigDecimal.ZERO;
        }
        transaksi.setDiskonPersen(diskonPersen);
        transaksi.setDiskon(diskonAmount);

        BigDecimal pajakPersen = fetchMasterDataValue(perusahaanId, "pajak");
        BigDecimal nominalPromo = transaksi.getNominalPromo() != null ? transaksi.getNominalPromo() : BigDecimal.ZERO;
        BigDecimal baseAmount = subtotalLayanan.add(subtotalBarang).subtract(diskonAmount).subtract(nominalPromo);
        BigDecimal nilaiPajak = baseAmount.multiply(pajakPersen).divide(BigDecimal.valueOf(100), 2,
                RoundingMode.HALF_UP);
        transaksi.setPajakPersen(pajakPersen);
        transaksi.setNilaiPajak(nilaiPajak);

        BigDecimal feePlatform = fetchMasterDataValue(perusahaanId, "fee_platform");
        transaksi.setFeePlatform(feePlatform);

        BigDecimal totalBiaya = baseAmount.add(nilaiPajak).add(feePlatform);
        transaksi.setTotalBiaya(totalBiaya);

        // ── Pembulatan ke atas kelipatan 100 ──
        BigDecimal finalTotalBiaya = totalBiaya
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(100));
        BigDecimal pembulatan = finalTotalBiaya.subtract(totalBiaya);
        transaksi.setFinalTotalBiaya(finalTotalBiaya);
        transaksi.setPembulatan(pembulatan);

        // ── Validasi Nominal Diterima jika lunas ──
        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            if (transaksi.getNominalDiterima() == null
                    || transaksi.getNominalDiterima().compareTo(finalTotalBiaya) < 0) {
                throw new BusinessException(
                        "pembayaran kurang Rp. " + finalTotalBiaya.subtract(transaksi.getNominalDiterima()));
            }
        }

        BigDecimal nominalDiterima = transaksi.getNominalDiterima() != null ? transaksi.getNominalDiterima()
                : BigDecimal.ZERO;
        BigDecimal selisih = nominalDiterima.subtract(finalTotalBiaya);
        BigDecimal kembalian = selisih.compareTo(BigDecimal.ZERO) > 0
                ? selisih.divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR).multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;
        transaksi.setKembalian(kembalian);

        Transaksi updated = transaksiRepository.save(transaksi);

        if ("lunas".equalsIgnoreCase(updated.getStatusPembayaran())) {
            processStockForTransaksi(updated, "PENGURANGAN_SERVIS", userId, perusahaanId, cabangId);
            // Catat pembayaran ke payment engine → mutasi kas/rekening.
            postPembayaranServis(updated, request.getAkunKasId(), perusahaanId, cabangId);
            notificationService.notifyTransaksiLunas(updated);
            // Aktifkan reminder yang belum OPEN (mis. transaksi dibuat saat belum lunas
            // dan dilunasi tanpa mengirim ulang daftar barang).
            activateReminders(updated, perusahaanId, cabangId);
            // Increment counter servis kendaraan
            // Aman langsung increment karena guard di atas sudah memastikan
            // transaksi sebelumnya pasti bukan lunas
            Kendaraan k = updated.getKendaraan();
            if (k != null) {
                k.setCounterServis(k.getCounterServis() != null ? k.getCounterServis() + 1 : 1);
                kendaraanRepository.save(k);
                log.info("Counter servis kendaraan ID: {} diincrement menjadi {}", k.getId(),
                        k.getCounterServis());
            }
        }

        LocalDate newTanggalServis = updated.getTanggalServis() != null
                ? updated.getTanggalServis().toLocalDate() : null;
        publishReportEvent(perusahaanId, cabangId, oldTanggalServis, newTanggalServis);
        return mapToResponse(updated);
    }

    /**
     * Update terbatas untuk mekanik: hanya mengubah status pengerjaan
     * ({@code statusServis}) dan keterangan. Tidak menyentuh item, harga, atau
     * status pembayaran. Status yang diizinkan: {@code proses} / {@code selesai}.
     */
    public TransaksiResponse updateStatusServis(Long id, UpdateStatusServisRequest request,
            Long perusahaanId, Long cabangId) {
        log.info("Mengupdate status servis transaksi ID: {}", id);

        Transaksi transaksi = transaksiRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if (!transaksi.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Transaksi tidak ditemukan");
        }

        String status = request.getStatusServis() != null ? request.getStatusServis().toLowerCase() : "";
        if (!"proses".equals(status) && !"selesai".equals(status)) {
            throw new BusinessException("Status servis hanya boleh 'proses' atau 'selesai'");
        }

        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            throw new BusinessException("Transaksi yang sudah lunas tidak dapat diubah");
        }
        if ("selesai".equalsIgnoreCase(transaksi.getStatusServis()) && !"selesai".equals(status)) {
            throw new BusinessException("Status servis yang sudah selesai tidak boleh diubah");
        }

        transaksi.setStatusServis(status);
        if (request.getKeterangan() != null) {
            transaksi.setKeterangan(request.getKeterangan());
        }

        Transaksi updated = transaksiRepository.save(transaksi);
        log.info("Status servis transaksi ID: {} diubah menjadi '{}'", id, status);
        return mapToResponse(updated);
    }

    // ───────────── DELETE ─────────────

    public Boolean deleteTransaksi(Long id, Long perusahaanId) {
        log.info("Menghapus transaksi ID: {}", id);

        Transaksi transaksi = transaksiRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));
        if (!transaksi.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Transaksi tidak ditemukan");
        }
        if (!"draft".equalsIgnoreCase(transaksi.getStatusServis())) {
            throw new BusinessException("Hanya transaksi dengan status draft yang dapat dihapus");
        }

        LocalDate tanggalServis = transaksi.getTanggalServis() != null
                ? transaksi.getTanggalServis().toLocalDate() : null;
        Long cabangId = transaksi.getCabang() != null ? transaksi.getCabang().getId() : null;

        transaksiRepository.deleteById(id);
        publishReportEvent(perusahaanId, cabangId, tanggalServis);
        return true;
    }

    // ───────────── HELPERS ─────────────

    /**
     * Mem-posting pembayaran servis ke payment engine saat transaksi menjadi lunas,
     * sehingga terjadi mutasi kas nyata (baris MutasiKas + update saldo akun).
     *
     * - cash/tunai → TUNAI, akun tipe KAS (dipilih user, atau default KAS).
     * - transfer   → TRANSFER, akun tipe BANK (rekening wajib dipilih user).
     * - qris       → QRIS, akun tipe BANK (rekening wajib dipilih user).
     *
     * Idempotensi & validasi tipe akun ditegakkan di {@link PembayaranService#post}.
     */
    private void postPembayaranServis(Transaksi trx, Long akunKasIdReq, Long perusahaanId, Long cabangId) {
        pembayaranService.postSatuMetode(
                KasConstant.ReferensiTipe.SERVICE,
                trx.getId(),
                KasConstant.Arah.MASUK,
                trx.getFinalTotalBiaya(),
                trx.getMetodeBayar(),
                akunKasIdReq,
                "Servis " + trx.getKodeTransaksi(),
                perusahaanId,
                cabangId);
    }

    private BigDecimal fetchMasterDataValue(Long perusahaanId, String key) {
        // Delegasi ke MasterDataService agar logika resolusi nilai (tenant → global)
        // konsisten dengan endpoint /master-data/tarif-config yang dipakai frontend.
        return masterDataService.getNumericValue(perusahaanId, key);
    }

    private void processStockForTransaksi(Transaksi transaksi, String referensiTipe,
            Long userId, Long perusahaanId, Long cabangId) {
        for (TransaksiBarang tb : transaksi.getTransaksiBarangList()) {
            stokService.recordStokLog(
                    tb.getBarang().getId(),
                    -tb.getJumlah(),
                    null,
                    referensiTipe,
                    transaksi.getId(),
                    perusahaanId,
                    cabangId,
                    userId);
        }
    }

    private TransaksiResponse mapToResponse(Transaksi t) {
        Map<Long, List<TransaksiLayananMekanik>> mekanikByLayanan = loadMekanikAssignments(t);

        List<TransaksiResponse.TransaksiLayananResponse> layananResponses = t.getTransaksiLayananList() != null
                ? t.getTransaksiLayananList().stream()
                        .map(tl -> {
                            List<TransaksiLayananMekanik> assignments = mekanikByLayanan
                                    .getOrDefault(tl.getId(), List.of());
                            List<Long> mekanikIds = assignments.stream()
                                    .map(a -> a.getMekanik().getId())
                                    .collect(Collectors.toList());
                            List<String> namaMekanikList = assignments.stream()
                                    .map(a -> a.getMekanik().getUser() != null ? a.getMekanik().getUser().getNama() : null)
                                    .filter(n -> n != null && !n.isBlank())
                                    .collect(Collectors.toList());
                            Mekanik first = tl.getMekanik();
                            if (first == null && !assignments.isEmpty()) {
                                first = assignments.get(0).getMekanik();
                            }
                            return TransaksiResponse.TransaksiLayananResponse.builder()
                                .id(tl.getId())
                                .type(tl.getLayanan() != null ? "master" : "manual")
                                .layananId(tl.getLayanan() != null ? tl.getLayanan().getId() : null)
                                .namaLayanan(tl.getNamaLayananSnapshot())
                                .durasi(tl.getDurasiLayananSnapshot())
                                .hargaLayanan(tl.getHargaLayananSnapshot())
                                .mekanikId(first != null ? first.getId() : null)
                                .namaMekanik(first != null && first.getUser() != null ? first.getUser().getNama() : null)
                                .mekanikIds(mekanikIds)
                                .namaMekanikList(namaMekanikList)
                                .keterangan(tl.getKeterangan())
                                .build();
                        })
                        .collect(Collectors.toList())
                : new ArrayList<>();

        List<TransaksiResponse.TransaksiBarangResponse> barangResponses = t.getTransaksiBarangList() != null
                ? t.getTransaksiBarangList().stream()
                        .map(tb -> TransaksiResponse.TransaksiBarangResponse.builder()
                                .id(tb.getId())
                                .barangId(tb.getBarang() != null ? tb.getBarang().getId() : null)
                                .namaBarang(tb.getNamaBarangSnapshot() != null ? tb.getNamaBarangSnapshot()
                                        : tb.getNamaBarang())
                                .kodeBarang(tb.getKodeBarang())
                                .jumlah(tb.getJumlah())
                                .hargaSatuan(tb.getHargaBarangSnapshot())
                                .subtotal(tb.getHargaBarangSnapshot() != null && tb.getJumlah() != null
                                        ? tb.getHargaBarangSnapshot().multiply(BigDecimal.valueOf(tb.getJumlah()))
                                        : BigDecimal.ZERO)
                                .satuan(tb.getSatuan())
                                .build())
                        .collect(Collectors.toList())
                : new ArrayList<>();

        Integer estimasiPengerjaan = layananResponses.stream()
                .mapToInt(l -> l.getDurasi() != null ? l.getDurasi() : 0)
                .sum();

        Kendaraan kendaraan = t.getKendaraan();

        return TransaksiResponse.builder()
                .id(t.getId())
                .kodeTransaksi(t.getKodeTransaksi())
                .pelangganId(t.getPelanggan() != null ? t.getPelanggan().getId().longValue() : null)
                .namaPelanggan(t.getPelanggan() != null ? t.getPelanggan().getNama() : null)
                // .noTelepon(t.getPelanggan() != null ? t.getPelanggan().getNoTelepon() : null)
                .kendaraanId(kendaraan != null ? kendaraan.getId() : null)
                .nomorPolisi(kendaraan != null ? kendaraan.getNomorPolisi() : null)
                .merkKendaraan(kendaraan != null ? kendaraan.getMerk() : null)
                .tipeKendaraan(kendaraan != null ? kendaraan.getTipe() : null)
                .tanggalServis(t.getTanggalServis())
                .kmServis(t.getKmServis())
                .keluhan(t.getKeluhan())
                .estimasiPengerjaan(estimasiPengerjaan)
                .subtotalLayanan(t.getSubtotalLayanan())
                .subtotalBarang(t.getSubtotalBarang())
                .diskon(t.getDiskon())
                .diskonPersen(t.getDiskonPersen())
                .promoId(t.getPromoId())
                .promoKode(t.getPromoKode())
                .promoNama(t.getPromoNama())
                .nominalPromo(t.getNominalPromo())
                .feePlatform(t.getFeePlatform())
                .pajakPersen(t.getPajakPersen())
                .nilaiPajak(t.getNilaiPajak())
                .totalBiaya(t.getTotalBiaya())
                .finalTotalBiaya(t.getFinalTotalBiaya())
                .pembulatan(t.getPembulatan())
                .metodeBayar(t.getMetodeBayar())
                .nominalDiterima(t.getNominalDiterima())
                .kembalian(t.getKembalian())
                .statusServis(t.getStatusServis())
                .statusPembayaran(t.getStatusPembayaran())
                .tanggalBayar(t.getTanggalBayar())
                .keterangan(t.getKeterangan())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .layanan(layananResponses)
                .barang(barangResponses)
                .build();
    }

    private List<Long> resolveMekanikIds(CreateTransaksiRequest.CreateTransaksiLayananItem item) {
        if (item.getMekanikIds() != null && !item.getMekanikIds().isEmpty()) {
            return item.getMekanikIds();
        }
        if (item.getMekanikId() != null) {
            return List.of(item.getMekanikId());
        }
        return List.of();
    }

    private void assignMekaniks(TransaksiLayanan tl, CreateTransaksiRequest.CreateTransaksiLayananItem item,
            Long perusahaanId) {
        List<Long> mekanikIds = resolveMekanikIds(item);
        if (mekanikIds.isEmpty()) {
            throw new BusinessException("Minimal satu mekanik wajib dipilih per layanan");
        }

        Mekanik first = null;
        for (Long mekanikId : mekanikIds) {
            Mekanik mekanik = mekanikRepository.findByIdAndPerusahaanId(mekanikId, perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Mekanik dengan ID " + mekanikId + " tidak ditemukan"));
            if (first == null) {
                first = mekanik;
            }
            TransaksiLayananMekanik assignment = TransaksiLayananMekanik.builder()
                    .transaksiLayanan(tl)
                    .mekanik(mekanik)
                    .build();
            tl.getMekanikAssignments().add(assignment);
        }
        tl.setMekanik(first);
    }

    private Map<Long, List<TransaksiLayananMekanik>> loadMekanikAssignments(Transaksi t) {
        if (t.getTransaksiLayananList() == null || t.getTransaksiLayananList().isEmpty()) {
            return Map.of();
        }
        List<Long> layananIds = t.getTransaksiLayananList().stream()
                .map(TransaksiLayanan::getId)
                .filter(id -> id != null)
                .collect(Collectors.toList());
        if (layananIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<TransaksiLayananMekanik>> grouped = new LinkedHashMap<>();
        for (TransaksiLayananMekanik assignment : transaksiLayananMekanikRepository.findByTransaksiLayananIdIn(layananIds)) {
            Long layananId = assignment.getTransaksiLayanan().getId();
            grouped.computeIfAbsent(layananId, k -> new ArrayList<>()).add(assignment);
        }
        return grouped;
    }
}