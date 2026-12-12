package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.constant.MetodePembayaran;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailInput;
import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.*;
import com.bengkel.mitra_bengkel.service.payment.PaymentMethodRegistry;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Orkestrator tunggal Payment Engine — satu-satunya jalan memposting pembayaran
 * (docs §4.2). Dipanggil oleh modul transaksi & kas manual. Menangani idempotensi,
 * split payment, pemetaan kategori otomatis, posting mutasi, dan void/reversal.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PembayaranService {

    private static final Logger log = LoggerFactory.getLogger(PembayaranService.class);

    private final PembayaranRepository pembayaranRepository;
    private final PembayaranDetailRepository pembayaranDetailRepository;
    private final MutasiKasRepository mutasiKasRepository;
    private final AkunKasRepository akunKasRepository;
    private final KategoriKasRepository kategoriKasRepository;
    private final MutasiKasService mutasiKasService;
    private final PaymentMethodRegistry paymentMethodRegistry;
    private final NomorTransaksiService nomorTransaksiService;
    private final CabangRepository cabangRepository;

    /**
     * Memposting pembayaran untuk sebuah dokumen sumber (atau kas manual).
     *
     * @param kategoriKasIdManual kategori pilihan user untuk KAS_MASUK/KAS_KELUAR;
     *                            null untuk sumber otomatis (dipetakan dari referensiTipe).
     */
    public Pembayaran post(
            String referensiTipe,
            Long referensiId,
            String arah,
            BigDecimal totalTagihan,
            List<PembayaranDetailInput> details,
            Long kategoriKasIdManual,
            String keterangan,
            Long perusahaanId,
            Long cabangId) {

        if (!KasConstant.Arah.VALID.contains(arah)) {
            throw new BusinessException("Arah pembayaran tidak valid: " + arah);
        }
        if (details == null || details.isEmpty()) {
            throw new BusinessException("Minimal satu metode pembayaran wajib diisi");
        }

        // a. Idempotensi — tolak jika sudah ada pembayaran POSTED untuk sumber otomatis.
        if (referensiId != null && pembayaranRepository
                .existsByPerusahaanIdAndReferensiTipeAndReferensiIdAndStatus(
                        perusahaanId, referensiTipe, referensiId, KasConstant.StatusPembayaran.POSTED)) {
            throw new BusinessException("Pembayaran untuk transaksi ini sudah tercatat");
        }

        // c. Validasi Σ nominal detail == totalTagihan (split payment).
        BigDecimal sumDetail = details.stream()
                .map(d -> d.getNominal() != null ? d.getNominal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalTagihan == null || totalTagihan.signum() <= 0) {
            throw new BusinessException("Total tagihan harus lebih dari 0");
        }
        if (sumDetail.compareTo(totalTagihan) != 0) {
            throw new BusinessException("Total metode pembayaran (" + sumDetail
                    + ") tidak sama dengan total tagihan (" + totalTagihan + ")");
        }

        Long userId = JwtContext.getCurrentUserId();

        // b. Header pembayaran (DRAFT) + kode PAY.
        String kodeCabang = resolveKodeCabang(perusahaanId, cabangId);
        String kode = nomorTransaksiService.generateKode(perusahaanId, cabangId, "PAY", kodeCabang);

        Pembayaran pembayaran = Pembayaran.builder()
                .kode(kode)
                .referensiTipe(referensiTipe)
                .referensiId(referensiId)
                .arah(arah)
                .totalTagihan(totalTagihan)
                .totalDibayar(BigDecimal.ZERO)
                .status(KasConstant.StatusPembayaran.DRAFT)
                .keterangan(keterangan)
                .createdBy(userId)
                .build();
        setTenant(pembayaran, perusahaanId, cabangId);
        pembayaran = pembayaranRepository.save(pembayaran);

        // Kategori: otomatis dari referensiTipe, atau manual (kas masuk/keluar).
        Long kategoriKasId = resolveKategoriKasId(referensiTipe, kategoriKasIdManual, perusahaanId);

        // d+4. Untuk tiap detail → validasi handler + catat mutasi.
        BigDecimal totalDibayar = BigDecimal.ZERO;
        for (PembayaranDetailInput input : details) {
            AkunKas akun = akunKasRepository.findByIdAndPerusahaanId(input.getAkunKasId(), perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException("Akun kas tidak ditemukan"));
            paymentMethodRegistry.get(input.getMetode()).validate(input, akun);

            PembayaranDetail detail = PembayaranDetail.builder()
                    .pembayaran(pembayaran)
                    .metode(input.getMetode().toUpperCase())
                    .akunKasId(input.getAkunKasId())
                    .nominal(input.getNominal())
                    .nominalDiterima(input.getNominalDiterima())
                    .kembalian(input.getKembalian())
                    .referensiEksternal(input.getReferensiEksternal())
                    .build();
            detail = pembayaranDetailRepository.save(detail);

            mutasiKasService.catat(
                    input.getAkunKasId(), arah, input.getNominal(), kategoriKasId,
                    referensiTipe, referensiId, detail.getId(),
                    keterangan != null ? keterangan : (referensiTipe + " " + pembayaran.getKode()),
                    perusahaanId, cabangId, userId);

            totalDibayar = totalDibayar.add(input.getNominal());
        }

        // Posting selesai.
        pembayaran.setStatus(KasConstant.StatusPembayaran.POSTED);
        pembayaran.setTanggalBayar(LocalDateTime.now());
        pembayaran.setTotalDibayar(totalDibayar);
        pembayaran = pembayaranRepository.save(pembayaran);

        log.info("Pembayaran {} POSTED — {} {} total {}", pembayaran.getKode(), arah, referensiTipe, totalDibayar);
        return pembayaran;
    }

    /**
     * Helper posting satu-metode (non split): dipakai modul dokumen (servis, penjualan,
     * pembelian cicilan, retur, refund) untuk mencatat mutasi kas dari sebuah metode
     * bayar string + rekening opsional.
     *
     * - metode dinormalisasi (cash/tunai→TUNAI, transfer→TRANSFER, qris→QRIS).
     * - TUNAI: pakai {@code akunKasIdReq} bila ada, else akun KAS default; error bila tidak ada.
     * - TRANSFER/QRIS: {@code akunKasIdReq} wajib (rekening BANK). Validasi tipe akun
     *   ditegakkan handler di {@link #post}.
     */
    public Pembayaran postSatuMetode(String referensiTipe, Long referensiId, String arah,
            BigDecimal total, String metodeBayar, Long akunKasIdReq,
            String keterangan, Long perusahaanId, Long cabangId) {

        String metode = MetodePembayaran.normalisasi(metodeBayar);

        Long akunKasId;
        if (MetodePembayaran.TUNAI.equals(metode)) {
            akunKasId = akunKasIdReq != null ? akunKasIdReq : resolveDefaultAkun(perusahaanId, KasConstant.TipeAkun.KAS);
            if (akunKasId == null) {
                throw new BusinessException("Belum ada akun kas (KAS) aktif untuk mencatat pembayaran tunai");
            }
        } else {
            if (akunKasIdReq == null) {
                throw new BusinessException("Pilih rekening tujuan untuk metode transfer/QRIS");
            }
            akunKasId = akunKasIdReq;
        }

        PembayaranDetailInput detail = PembayaranDetailInput.builder()
                .metode(metode)
                .akunKasId(akunKasId)
                .nominal(total)
                .build();

        return post(referensiTipe, referensiId, arah, total, List.of(detail), null,
                keterangan, perusahaanId, cabangId);
    }

    /** Akun default per tipe (isDefault diprioritaskan, fallback akun aktif pertama). */
    private Long resolveDefaultAkun(Long perusahaanId, String tipe) {
        List<AkunKas> akun = akunKasRepository.findDefaultByTipe(perusahaanId, tipe, PageRequest.of(0, 1));
        return akun.isEmpty() ? null : akun.get(0).getId();
    }

    /**
     * Void pembayaran POSTED untuk sebuah dokumen sumber (reversal semua mutasinya).
     * No-op bila tidak ada pembayaran POSTED. Dipakai saat pembatalan (mis. batal cicilan).
     */
    public void voidByReferensi(String referensiTipe, Long referensiId, Long perusahaanId) {
        if (referensiId == null) return;
        pembayaranRepository.findByPerusahaanIdAndReferensiTipeAndReferensiIdAndStatus(
                perusahaanId, referensiTipe, referensiId, KasConstant.StatusPembayaran.POSTED)
                .ifPresent(p -> voidPembayaran(p.getId(), perusahaanId));
    }

    /**
     * Membatalkan pembayaran: reversal semua mutasi aktifnya (saldo dikembalikan),
     * lalu status VOID. Jejak asli tetap ada (docs §12).
     */
    public Pembayaran voidPembayaran(Long pembayaranId, Long perusahaanId) {
        Pembayaran pembayaran = pembayaranRepository.findByIdAndPerusahaanId(pembayaranId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembayaran tidak ditemukan"));
        if (KasConstant.StatusPembayaran.VOID.equals(pembayaran.getStatus())) {
            throw new BusinessException("Pembayaran sudah dibatalkan");
        }
        if (!KasConstant.StatusPembayaran.POSTED.equals(pembayaran.getStatus())) {
            throw new BusinessException("Hanya pembayaran POSTED yang bisa dibatalkan");
        }

        Long userId = JwtContext.getCurrentUserId();
        List<PembayaranDetail> details = pembayaranDetailRepository.findByPembayaranId(pembayaranId);
        List<Long> detailIds = details.stream().map(PembayaranDetail::getId).toList();
        if (!detailIds.isEmpty()) {
            for (MutasiKas mutasi : mutasiKasRepository.findActiveByPembayaranDetailIds(detailIds)) {
                mutasiKasService.reversal(mutasi, userId);
            }
        }

        pembayaran.setStatus(KasConstant.StatusPembayaran.VOID);
        pembayaran.setUpdatedBy(userId);
        pembayaran = pembayaranRepository.save(pembayaran);

        log.info("Pembayaran {} di-VOID oleh user {}", pembayaran.getKode(), userId);
        return pembayaran;
    }

    // ─── Sisi baca ───────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public com.bengkel.mitra_bengkel.dto.common.PaginationResponse<com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse> getAll(
            int page, int perPage, String referensiTipe, String status, String search, Long perusahaanId) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(
                page - 1, com.bengkel.mitra_bengkel.util.PaginationUtil.clampLimit(perPage),
                org.springframework.data.domain.Sort.by("createdAt").descending());
        String rt = (referensiTipe != null && !referensiTipe.isBlank()) ? referensiTipe : null;
        String st = (status != null && !status.isBlank()) ? status : null;
        String s = (search != null && !search.isBlank()) ? search : null;

        org.springframework.data.domain.Page<Pembayaran> result =
                pembayaranRepository.findAllByFilter(perusahaanId, rt, st, s, pageable);
        List<com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse> data =
                result.getContent().stream().map(this::mapToResponse).toList();

        return com.bengkel.mitra_bengkel.dto.common.PaginationResponse
                .<com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse>builder()
                .data(data).currentPage(page).perPage(perPage)
                .totalItems(result.getTotalElements()).totalPages(result.getTotalPages())
                .hasNext(result.hasNext()).hasPrevious(result.hasPrevious())
                .build();
    }

    @Transactional(readOnly = true)
    public com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse getById(Long id, Long perusahaanId) {
        Pembayaran p = pembayaranRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembayaran tidak ditemukan"));
        return mapToResponse(p);
    }

    private com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse mapToResponse(Pembayaran p) {
        List<com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailResponse> details =
                pembayaranDetailRepository.findByPembayaranId(p.getId()).stream()
                        .map(d -> com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailResponse.builder()
                                .id(d.getId()).metode(d.getMetode()).akunKasId(d.getAkunKasId())
                                .nominal(d.getNominal()).nominalDiterima(d.getNominalDiterima())
                                .kembalian(d.getKembalian()).referensiEksternal(d.getReferensiEksternal())
                                .build())
                        .toList();
        return com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse.builder()
                .id(p.getId()).kode(p.getKode()).referensiTipe(p.getReferensiTipe()).referensiId(p.getReferensiId())
                .arah(p.getArah()).totalTagihan(p.getTotalTagihan()).totalDibayar(p.getTotalDibayar())
                .status(p.getStatus()).tanggalBayar(p.getTanggalBayar()).keterangan(p.getKeterangan())
                .createdAt(p.getCreatedAt()).details(details)
                .build();
    }

    private Long resolveKategoriKasId(String referensiTipe, Long kategoriKasIdManual, Long perusahaanId) {
        // Kas manual — kategori dipilih user.
        if (KasConstant.ReferensiTipe.KAS_MASUK.equals(referensiTipe)
                || KasConstant.ReferensiTipe.KAS_KELUAR.equals(referensiTipe)) {
            if (kategoriKasIdManual == null) {
                throw new BusinessException("Kategori kas wajib dipilih untuk kas manual");
            }
            return kategoriKasIdManual;
        }
        // Sumber otomatis — petakan dari referensiTipe.
        String kodeKategori = KasConstant.KATEGORI_OTOMATIS.get(referensiTipe);
        if (kodeKategori == null) {
            return kategoriKasIdManual; // fallback (mis. tipe belum dipetakan)
        }
        return kategoriKasRepository.findByPerusahaanIdAndKode(perusahaanId, kodeKategori)
                .map(KategoriKas::getId)
                .orElse(null);
    }

    private String resolveKodeCabang(Long perusahaanId, Long cabangId) {
        if (cabangId == null) {
            return "PST";
        }
        return cabangRepository.findByIdAndPerusahaanId(cabangId, perusahaanId)
                .map(Cabang::getKodeCabang)
                .orElse("PST");
    }

    private void setTenant(Pembayaran pembayaran, Long perusahaanId, Long cabangId) {
        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        pembayaran.setPerusahaan(perusahaan);
        if (cabangId != null) {
            Cabang cabang = new Cabang();
            cabang.setId(cabangId);
            pembayaran.setCabang(cabang);
        }
    }
}
