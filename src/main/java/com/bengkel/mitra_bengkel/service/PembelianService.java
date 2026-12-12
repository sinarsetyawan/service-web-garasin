package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.constant.MetodePembayaran;
import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.pembelian.*;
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
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class PembelianService {

    private static final Logger log = LoggerFactory.getLogger(PembelianService.class);
    private final PembelianRepository pembelianRepository;
    private final SupplierRepository supplierRepository;
    private final BarangRepository barangRepository;
    private final StokService stokService;
    private final BarangStokService barangStokService;
    private final MasterDataRepository masterDataRepository;
    private final com.bengkel.mitra_bengkel.service.NomorTransaksiService nomorTransaksiService;
    private final com.bengkel.mitra_bengkel.repository.CabangRepository cabangRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final PembayaranService pembayaranService;

    private void publishReportEvent(Long perusahaanId, Long cabangId, LocalDate... dates) {
        if (perusahaanId == null || dates == null) return;
        eventPublisher.publishEvent(ReportRecomputeEvent.of(perusahaanId, cabangId, dates));
    }

    public PaginationResponse<PembelianResponse> getAllPembelianWithPagination(int page, int perPage,
            String search, String status,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId) {
        log.info(
                "Mengambil pembelian with pagination - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}",
                page, perPage,
                search, status, startDate, endDate);

        if (status != null && status.trim().isEmpty()) {
            status = null;
        }

        LocalDate startLocalDate = null;
        LocalDate endLocalDate = null;

        if (startDate != null && !startDate.trim().isEmpty()) {
            startLocalDate = LocalDate.parse(startDate);
        }

        if (endDate != null && !endDate.trim().isEmpty()) {
            endLocalDate = LocalDate.parse(endDate);
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<Pembelian> pembelianPage;

        if (search != null && !search.trim().isEmpty()) {
            pembelianPage = pembelianRepository.searchByKeywordAndTenantAndStatus(search, perusahaanId, cabangId,
                    status, startLocalDate, endLocalDate, pageable);
        } else {
            pembelianPage = pembelianRepository.findAllByPerusahaanIdAndCabangIdAndStatus(perusahaanId, cabangId,
                    status, startLocalDate, endLocalDate, pageable);
        }

        List<PembelianResponse> data = pembelianPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<PembelianResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(pembelianPage.getTotalElements())
                .totalPages(pembelianPage.getTotalPages())
                .hasNext(pembelianPage.hasNext())
                .hasPrevious(pembelianPage.hasPrevious())
                .build();
    }

    public PembelianResponse savePembelian(CreatePembelianRequest request, Long perusahaanId, Long cabangId) {
        log.info("Menyimpan pembelian baru untuk supplier: {}", request.getSupplierId());
        Long userId = JwtContext.getCurrentUserId();

        Supplier supplier = supplierRepository
                .findByIdAndPerusahaanId(request.getSupplierId(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));

        Pembelian pembelian = new Pembelian();
        pembelian.setSupplier(supplier);
        pembelian.setTanggalPembelian(LocalDateTime.now());
        pembelian.setDiskon(request.getDiskon() != null ? request.getDiskon() : BigDecimal.ZERO);

        Integer persentasePajak = fetchMasterDataValue(perusahaanId, "pajak_pembelian").intValue();
        pembelian.setPersentasePajak(persentasePajak);

        pembelian.setStatusPembelian(request.getStatusPembelian() != null ? request.getStatusPembelian() : "DRAFT");
        if ("lunas".equalsIgnoreCase(pembelian.getStatusPembelian())) {
            pembelian.setTanggalBayar(LocalDateTime.now());
        }

        pembelian.setKeterangan(request.getKeterangan());
        pembelian.setCreatedBy(userId);

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        pembelian.setPerusahaan(perusahaan);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);
        pembelian.setCabang(cabang);

        BigDecimal subtotal = BigDecimal.ZERO;
        List<PembelianDetail> details = new ArrayList<>();

        for (CreatePembelianDetailRequest detailReq : request.getDetails()) {
            Barang barang = barangRepository
                    .findByIdAndPerusahaanId(detailReq.getBarangId(), perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Barang dengan ID " + detailReq.getBarangId() + " tidak ditemukan"));

            BigDecimal hargaJual = barangStokService.resolveHargaJual(barang, cabangId);

            PembelianDetail detail = new PembelianDetail();
            detail.setPembelian(pembelian);
            detail.setBarang(barang);
            detail.setNamaBarangSnapshot(barangStokService.resolveNama(barang, cabangId));
            detail.setHargaBeli(hargaJual);
            detail.setJumlah(detailReq.getJumlah());

            BigDecimal detailSubtotal = hargaJual.multiply(new BigDecimal(detailReq.getJumlah()));
            detail.setSubtotal(detailSubtotal);
            detail.setHargaBarangSnapshot(hargaJual);

            detail.setCreatedBy(userId);
            detail.setPerusahaan(perusahaan);
            detail.setCabang(cabang);

            subtotal = subtotal.add(detailSubtotal);
            details.add(detail);
        }

        pembelian.setSubtotal(subtotal);
        BigDecimal baseAmount = subtotal.subtract(pembelian.getDiskon());
        BigDecimal nilaiPajak = baseAmount.multiply(new BigDecimal(pembelian.getPersentasePajak()))
                .divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
        pembelian.setNilaiPajak(nilaiPajak);

        BigDecimal total = baseAmount.add(nilaiPajak);
        pembelian.setTotalPembelian(total);

        // Rounding down to nearest 100
        BigDecimal finalTotal = total.divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR)
                .multiply(BigDecimal.valueOf(100));
        BigDecimal pembulatanAmount = finalTotal.subtract(total);
        pembelian.setFinalTotal(finalTotal);
        pembelian.setPembulatan(pembulatanAmount.intValue());

        pembelian.setDetails(details);

        // Hutang supplier (cicil): boleh menyertakan angsuran awal (fleksibel).
        // total_dibayar & sisa_hutang dihitung ulang di buildCicilan.
        pembelian.setTotalDibayar(BigDecimal.ZERO);
        pembelian.setSisaHutang(BigDecimal.ZERO);
        if (isCicil(pembelian.getStatusPembelian())) {
            // Jatuh tempo (deadline pelunasan) diinput terpisah dari tanggal angsuran.
            if (request.getJatuhTempo() == null) {
                throw new BusinessException("Tanggal jatuh tempo wajib diisi untuk pembelian tempo");
            }
            pembelian.setJatuhTempo(request.getJatuhTempo());
            buildCicilan(pembelian, request.getCicilan(), finalTotal, userId, perusahaan, cabang);
        }

        // Generate kodePembelian menggunakan NomorTransaksiService
        com.bengkel.mitra_bengkel.entity.Cabang cabangEntity = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        String generatedKode = nomorTransaksiService.generateKode(
                perusahaanId,
                cabangId,
                "PB",
                cabangEntity.getKodeCabang());

        pembelian.setKodePembelian(generatedKode);

        Pembelian savedPembelian = pembelianRepository.save(pembelian);

        // Barang langsung diterima saat pembelian lunas ATAU cicilan (hutang supplier)
        if (shouldAddStock(savedPembelian)) {
            processStockForPembelian(savedPembelian, "PENAMBAHAN_PEMBELIAN", userId, perusahaanId, cabangId);
        }

        // Catat tiap angsuran awal ke payment engine → mutasi kas (arah KELUAR).
        if (isCicil(request.getStatusPembelian()) && request.getCicilan() != null && !request.getCicilan().isEmpty()) {
            postCicilanAwal(savedPembelian, request.getCicilan(), perusahaanId, cabangId);
        } else if (isLunasDirect(request.getStatusPembelian())
                && "lunas".equalsIgnoreCase(savedPembelian.getStatusPembelian())) {
            validatePembayaranLunas(request.getMetodeBayar(), request.getAkunKasId());
            postPembayaranPembelian(savedPembelian, request.getMetodeBayar(), request.getAkunKasId(),
                    perusahaanId, cabangId);
        }

        publishReportEvent(perusahaanId, cabangId,
                savedPembelian.getTanggalPembelian() != null ? savedPembelian.getTanggalPembelian().toLocalDate() : LocalDate.now());
        return mapToResponse(savedPembelian);
    }

    /**
     * Post pembayaran untuk angsuran awal (create pembelian). Rekening per baris diambil
     * dari request via urutan cicilanKe (buildCicilan menetapkan cicilanKe 1..n sesuai urutan).
     */
    private void postCicilanAwal(Pembelian pembelian, List<CicilanRequest> reqs, Long perusahaanId, Long cabangId) {
        if (reqs == null || reqs.isEmpty()) return;
        for (PembelianCicilan cicilan : pembelian.getCicilan()) {
            if (!isCicilanActive(cicilan)) continue;
            Integer ke = cicilan.getCicilanKe();
            Long akunKasId = (ke != null && ke >= 1 && ke <= reqs.size()) ? reqs.get(ke - 1).getAkunKasId() : null;
            postCicilan(pembelian, cicilan, akunKasId, perusahaanId, cabangId);
        }
    }

    /** Catat satu angsuran hutang ke payment engine (referensiId = cicilan.id). */
    private void postCicilan(Pembelian pembelian, PembelianCicilan cicilan, Long akunKasIdReq,
            Long perusahaanId, Long cabangId) {
        pembayaranService.postSatuMetode(
                KasConstant.ReferensiTipe.CICILAN_HUTANG,
                cicilan.getId(),
                KasConstant.Arah.KELUAR,
                cicilan.getNominal(),
                cicilan.getMetodePembayaran(),
                akunKasIdReq,
                "Angsuran hutang " + pembelian.getKodePembelian(),
                perusahaanId,
                cabangId);
    }

    /** Catat pembayaran pembelian lunas ke payment engine → mutasi kas (arah KELUAR). */
    private void postPembayaranPembelian(Pembelian pembelian, String metodeBayar, Long akunKasIdReq,
            Long perusahaanId, Long cabangId) {
        pembayaranService.postSatuMetode(
                KasConstant.ReferensiTipe.PEMBELIAN,
                pembelian.getId(),
                KasConstant.Arah.KELUAR,
                pembelian.getFinalTotal(),
                metodeBayar,
                akunKasIdReq,
                "Pembelian " + pembelian.getKodePembelian(),
                perusahaanId,
                cabangId);
    }

    private boolean isLunasDirect(String requestedStatus) {
        return requestedStatus != null && "lunas".equalsIgnoreCase(requestedStatus);
    }

    private void validatePembayaranLunas(String metodeBayar, Long akunKasId) {
        if (metodeBayar == null || metodeBayar.isBlank()) {
            throw new BusinessException("Metode bayar wajib dipilih untuk pembelian lunas");
        }
        String metode = MetodePembayaran.normalisasi(metodeBayar);
        if ((MetodePembayaran.TRANSFER.equals(metode) || MetodePembayaran.QRIS.equals(metode))
                && akunKasId == null) {
            throw new BusinessException("Pilih rekening tujuan untuk metode transfer/QRIS");
        }
    }

    public PembelianResponse updatePembelian(Long id, UpdatePembelianRequest request, Long perusahaanId,
            Long cabangId) {
        log.info("Mengupdate pembelian ID: {}", id);
        Long userId = JwtContext.getCurrentUserId();
        Pembelian pembelian = pembelianRepository.findByIdAndPerusahaanIdAndCabangId(id, perusahaanId, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembelian tidak ditemukan"));

        if ("lunas".equalsIgnoreCase(pembelian.getStatusPembelian())) {
            throw new BusinessException("Pembelian yang sudah lunas tidak dapat diubah");
        }
        if (isCicil(pembelian.getStatusPembelian())) {
            throw new BusinessException(
                    "Pembelian berstatus cicil tidak dapat diubah. Gunakan menu Hutang Supplier untuk menambah angsuran.");
        }

        Supplier supplier = supplierRepository
                .findByIdAndPerusahaanId(request.getSupplierId(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));

        pembelian.setSupplier(supplier);
        pembelian.setTanggalPembelian(LocalDateTime.now());
        pembelian.setDiskon(request.getDiskon() != null ? request.getDiskon() : BigDecimal.ZERO);

        Integer persentasePajak = fetchMasterDataValue(perusahaanId, "pajak_pembelian").intValue();
        pembelian.setPersentasePajak(persentasePajak);

        pembelian.setKeterangan(request.getKeterangan());
        pembelian.setUpdatedBy(userId);
        pembelian.getDetails().clear();
        pembelian.getCicilan().clear();

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CreatePembelianDetailRequest detailReq : request.getDetails()) {
            Barang barang = barangRepository
                    .findByIdAndPerusahaanId(detailReq.getBarangId(), perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Barang dengan ID " + detailReq.getBarangId() + " tidak ditemukan"));

            BigDecimal hargaJual = barangStokService.resolveHargaJual(barang, cabangId);

            PembelianDetail detail = new PembelianDetail();
            detail.setPembelian(pembelian);
            detail.setBarang(barang);
            detail.setNamaBarangSnapshot(barangStokService.resolveNama(barang, cabangId));
            detail.setHargaBeli(hargaJual);
            detail.setJumlah(detailReq.getJumlah());

            BigDecimal detailSubtotal = hargaJual.multiply(new BigDecimal(detailReq.getJumlah()));
            detail.setSubtotal(detailSubtotal);
            detail.setHargaBarangSnapshot(hargaJual);

            detail.setCreatedBy(userId);
            detail.setPerusahaan(pembelian.getPerusahaan());
            detail.setCabang(pembelian.getCabang());

            subtotal = subtotal.add(detailSubtotal);
            pembelian.getDetails().add(detail);
        }

        pembelian.setSubtotal(subtotal);
        BigDecimal baseAmount = subtotal.subtract(pembelian.getDiskon());
        BigDecimal nilaiPajak = baseAmount.multiply(new BigDecimal(pembelian.getPersentasePajak()))
                .divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
        pembelian.setNilaiPajak(nilaiPajak);

        BigDecimal total = baseAmount.add(nilaiPajak);
        pembelian.setTotalPembelian(total);

        // Rounding down to nearest 100
        BigDecimal finalTotal = total.divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR)
                .multiply(BigDecimal.valueOf(100));
        BigDecimal pembulatanAmount = finalTotal.subtract(total);
        pembelian.setFinalTotal(finalTotal);
        pembelian.setPembulatan(pembulatanAmount.intValue());

        if (request.getStatusPembelian() != null) {
            if ("lunas".equalsIgnoreCase(request.getStatusPembelian()) && pembelian.getTanggalBayar() == null) {
                pembelian.setTanggalBayar(LocalDateTime.now());
            }
            pembelian.setStatusPembelian(request.getStatusPembelian());
        }

        // Hutang supplier (cicil): boleh menyertakan angsuran awal (fleksibel).
        pembelian.setTotalDibayar(BigDecimal.ZERO);
        pembelian.setSisaHutang(BigDecimal.ZERO);
        if (isCicil(pembelian.getStatusPembelian())) {
            // Jatuh tempo (deadline pelunasan) diinput terpisah dari tanggal angsuran.
            if (request.getJatuhTempo() == null) {
                throw new BusinessException("Tanggal jatuh tempo wajib diisi untuk pembelian tempo");
            }
            pembelian.setJatuhTempo(request.getJatuhTempo());
            buildCicilan(pembelian, request.getCicilan(), finalTotal, userId,
                    pembelian.getPerusahaan(), pembelian.getCabang());
        } else {
            pembelian.setJatuhTempo(null);
        }

        Pembelian updatedPembelian = pembelianRepository.save(pembelian);

        // Barang langsung diterima saat pembelian lunas ATAU cicilan (hutang supplier)
        if (shouldAddStock(updatedPembelian)) {
            processStockForPembelian(updatedPembelian, "PENAMBAHAN_PEMBELIAN", userId, perusahaanId, cabangId);
        }

        if (isCicil(request.getStatusPembelian()) && request.getCicilan() != null && !request.getCicilan().isEmpty()) {
            postCicilanAwal(updatedPembelian, request.getCicilan(), perusahaanId, cabangId);
        } else if (isLunasDirect(request.getStatusPembelian())
                && "lunas".equalsIgnoreCase(updatedPembelian.getStatusPembelian())) {
            validatePembayaranLunas(request.getMetodeBayar(), request.getAkunKasId());
            postPembayaranPembelian(updatedPembelian, request.getMetodeBayar(), request.getAkunKasId(),
                    perusahaanId, cabangId);
        }

        publishReportEvent(perusahaanId, cabangId,
                updatedPembelian.getTanggalPembelian() != null ? updatedPembelian.getTanggalPembelian().toLocalDate() : LocalDate.now());
        return mapToResponse(updatedPembelian);
    }

    public Boolean deletePembelian(Long id, Long perusahaanId, Long cabangId) {
        log.info("Menghapus pembelian ID: {}", id);
        Pembelian pembelian = pembelianRepository.findByIdAndPerusahaanIdAndCabangId(id, perusahaanId, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembelian tidak ditemukan"));

        // Pembelian yang sudah menambah stok (lunas/cicil) tidak boleh dihapus permanen —
        // gunakan Batal Pembelian (soft-cancel) agar stok dibalik & riwayat tetap utuh.
        if ("lunas".equalsIgnoreCase(pembelian.getStatusPembelian())) {
            throw new BusinessException("Pembelian yang sudah lunas tidak dapat dihapus");
        }
        if (isCicil(pembelian.getStatusPembelian())) {
            throw new BusinessException(
                    "Pembelian tempo tidak dapat dihapus. Gunakan Batal Pembelian agar stok dibalik dan riwayat tersimpan.");
        }

        LocalDate tanggal = pembelian.getTanggalPembelian() != null ? pembelian.getTanggalPembelian().toLocalDate() : null;
        pembelianRepository.delete(pembelian);
        publishReportEvent(perusahaanId, cabangId, tanggal);
        return true;
    }

    private boolean shouldAddStock(Pembelian pembelian) {
        return "lunas".equalsIgnoreCase(pembelian.getStatusPembelian())
                || isCicil(pembelian.getStatusPembelian());
    }

    /** Penanda pembelian hutang supplier (cicil). */
    private boolean isCicil(String statusPembelian) {
        return "cicil".equalsIgnoreCase(statusPembelian);
    }

    /**
     * Membangun daftar angsuran awal (opsional) dari request. Nominal FLEKSIBEL —
     * tidak divalidasi harus sama dengan finalTotal. Menetapkan cicilanKe berurutan,
     * total_dibayar, dan sisa_hutang. Jatuh tempo TIDAK diturunkan dari tanggal
     * angsuran — diinput terpisah oleh pemanggil (lihat savePembelian/updatePembelian).
     */
    private void buildCicilan(Pembelian pembelian, List<CicilanRequest> cicilanReqs, BigDecimal finalTotal,
            Long userId, Perusahaan perusahaan, Cabang cabang) {
        BigDecimal totalDibayar = BigDecimal.ZERO;
        int cicilanKe = 0;

        if (cicilanReqs != null) {
            for (CicilanRequest req : cicilanReqs) {
                if (!MetodePembayaran.isValid(req.getMetodePembayaran())) {
                    throw new BusinessException("Metode pembayaran cicilan tidak valid: " + req.getMetodePembayaran());
                }
                cicilanKe++;
                PembelianCicilan cicilan = new PembelianCicilan();
                cicilan.setPembelian(pembelian);
                cicilan.setTanggalCicil(req.getTanggalCicil());
                cicilan.setNominal(req.getNominal());
                cicilan.setMetodePembayaran(req.getMetodePembayaran().toUpperCase());
                cicilan.setCicilanKe(cicilanKe);
                cicilan.setKeterangan(req.getKeterangan());
                cicilan.setCreatedBy(userId);
                cicilan.setPerusahaan(perusahaan);
                cicilan.setCabang(cabang);

                totalDibayar = totalDibayar.add(req.getNominal());

                pembelian.getCicilan().add(cicilan);
            }
        }

        pembelian.setTotalDibayar(totalDibayar);
        BigDecimal sisa = finalTotal.subtract(totalDibayar);
        pembelian.setSisaHutang(sisa.max(BigDecimal.ZERO));

        // Bila angsuran awal sudah melunasi hutang, status langsung lunas.
        if (sisa.compareTo(BigDecimal.ZERO) <= 0) {
            pembelian.setStatusPembelian("lunas");
            if (pembelian.getTanggalBayar() == null) {
                pembelian.setTanggalBayar(LocalDateTime.now());
            }
        }
    }

    /**
     * Menambah satu angsuran (cicilan) pada pembelian hutang supplier.
     * Nominal fleksibel; setiap angsuran mendapat urutan cicilanKe. Bila hutang
     * lunas (sisa &lt;= 0), status pembelian otomatis menjadi "lunas".
     */
    public PembelianResponse tambahCicilan(Long pembelianId, TambahCicilanRequest request, Long perusahaanId,
            Long cabangId) {
        log.info("Menambah angsuran untuk pembelian ID: {}", pembelianId);
        Long userId = JwtContext.getCurrentUserId();

        Pembelian pembelian = pembelianRepository.findByIdAndPerusahaanIdAndCabangId(pembelianId, perusahaanId, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembelian tidak ditemukan"));

        if (!isCicil(pembelian.getStatusPembelian())) {
            throw new BusinessException("Angsuran hanya dapat ditambahkan pada pembelian berstatus cicil");
        }
        if (!MetodePembayaran.isValid(request.getMetodePembayaran())) {
            throw new BusinessException("Metode pembayaran cicilan tidak valid: " + request.getMetodePembayaran());
        }

        int cicilanKe = pembelian.getCicilan().size() + 1;

        PembelianCicilan cicilan = new PembelianCicilan();
        cicilan.setPembelian(pembelian);
        cicilan.setTanggalCicil(request.getTanggalCicil());
        cicilan.setNominal(request.getNominal());
        cicilan.setMetodePembayaran(request.getMetodePembayaran().toUpperCase());
        cicilan.setCicilanKe(cicilanKe);
        cicilan.setKeterangan(request.getKeterangan());
        cicilan.setCreatedBy(userId);
        cicilan.setPerusahaan(pembelian.getPerusahaan());
        cicilan.setCabang(pembelian.getCabang());
        pembelian.getCicilan().add(cicilan);

        // Recompute total dibayar & sisa hutang dari angsuran ACTIVE.
        BigDecimal sisa = recomputeTotals(pembelian);
        pembelian.setUpdatedBy(userId);

        if (sisa.compareTo(BigDecimal.ZERO) <= 0) {
            pembelian.setStatusPembelian("lunas");
            if (pembelian.getTanggalBayar() == null) {
                pembelian.setTanggalBayar(LocalDateTime.now());
            }
        }

        Pembelian saved = pembelianRepository.save(pembelian);

        // Catat angsuran ini ke payment engine → mutasi kas (arah KELUAR).
        PembelianCicilan savedCicilan = saved.getCicilan().stream()
                .filter(c -> Objects.equals(c.getCicilanKe(), cicilanKe))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Gagal menyimpan angsuran"));
        postCicilan(saved, savedCicilan, request.getAkunKasId(), perusahaanId, cabangId);

        publishReportEvent(perusahaanId, cabangId,
                saved.getTanggalPembelian() != null ? saved.getTanggalPembelian().toLocalDate() : LocalDate.now());
        return mapToResponse(saved);
    }

    /** Angsuran dianggap aktif bila status null (data lama) atau bukan CANCELLED. */
    private boolean isCicilanActive(PembelianCicilan cicilan) {
        return !"CANCELLED".equalsIgnoreCase(cicilan.getStatus());
    }

    /**
     * Menghitung ulang total_dibayar &amp; sisa_hutang dari seluruh angsuran ACTIVE,
     * lalu menetapkannya pada pembelian. Mengembalikan nilai sisa (belum di-floor)
     * agar pemanggil dapat memutuskan transisi status lunas/cicil.
     */
    private BigDecimal recomputeTotals(Pembelian pembelian) {
        BigDecimal totalDibayar = pembelian.getCicilan().stream()
                .filter(this::isCicilanActive)
                .map(PembelianCicilan::getNominal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        pembelian.setTotalDibayar(totalDibayar);
        BigDecimal sisa = pembelian.getFinalTotal().subtract(totalDibayar);
        pembelian.setSisaHutang(sisa.max(BigDecimal.ZERO));
        return sisa;
    }

    /**
     * Membatalkan (soft-cancel) satu angsuran. Angsuran tetap tersimpan sebagai
     * riwayat (status CANCELLED + audit siapa/kapan/alasan), tidak lagi dihitung ke
     * total_dibayar/sisa_hutang. Bila pembatalan membuat hutang tidak lunas lagi,
     * status pembelian dikembalikan ke "cicil".
     */
    public PembelianResponse batalCicilan(Long pembelianId, Long cicilanId, String alasan, Long perusahaanId,
            Long cabangId) {
        log.info("Membatalkan angsuran ID: {} pada pembelian ID: {}", cicilanId, pembelianId);
        Long userId = JwtContext.getCurrentUserId();

        Pembelian pembelian = pembelianRepository.findByIdAndPerusahaanIdAndCabangId(pembelianId, perusahaanId, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembelian tidak ditemukan"));

        PembelianCicilan cicilan = pembelian.getCicilan().stream()
                .filter(c -> c.getId() != null && c.getId().equals(cicilanId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Angsuran tidak ditemukan"));

        if (!isCicilanActive(cicilan)) {
            throw new BusinessException("Angsuran sudah dibatalkan");
        }

        cicilan.setStatus("CANCELLED");
        cicilan.setCancelledAt(LocalDateTime.now());
        cicilan.setCancelledBy(userId);
        cicilan.setCancelReason(alasan);

        // Reversal mutasi kas angsuran yang dibatalkan (saldo dikembalikan).
        pembayaranService.voidByReferensi(KasConstant.ReferensiTipe.CICILAN_HUTANG, cicilan.getId(), perusahaanId);

        BigDecimal sisa = recomputeTotals(pembelian);
        pembelian.setUpdatedBy(userId);

        // Bila pembatalan membuat hutang belum lunas, kembalikan status ke cicil.
        if (sisa.compareTo(BigDecimal.ZERO) > 0 && "lunas".equalsIgnoreCase(pembelian.getStatusPembelian())) {
            pembelian.setStatusPembelian("cicil");
            pembelian.setTanggalBayar(null);
        }

        Pembelian saved = pembelianRepository.save(pembelian);
        publishReportEvent(perusahaanId, cabangId,
                saved.getTanggalPembelian() != null ? saved.getTanggalPembelian().toLocalDate() : LocalDate.now());
        return mapToResponse(saved);
    }

    /**
     * Membatalkan (soft-cancel) seluruh pembelian tempo. Berbeda dari retur (barang
     * dikembalikan ke supplier) — ini menganulir transaksi: stok yang sempat masuk
     * dibalik, semua angsuran di-CANCELLED, hutang dinolkan, status menjadi "batal"
     * dengan jejak audit (kapan/siapa/alasan). Riwayat tetap tersimpan penuh.
     *
     * Hanya berlaku untuk status "cicil". Bila stok barang sudah tidak cukup untuk
     * dibalik (sebagian terjual/diretur), pembatalan ditolak dan diarahkan ke retur.
     */
    public PembelianResponse batalPembelian(Long id, String alasan, Long perusahaanId, Long cabangId) {
        log.info("Membatalkan pembelian tempo ID: {}", id);
        Long userId = JwtContext.getCurrentUserId();

        Pembelian pembelian = pembelianRepository.findByIdAndPerusahaanIdAndCabangId(id, perusahaanId, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Pembelian tidak ditemukan"));

        if ("batal".equalsIgnoreCase(pembelian.getStatusPembelian())) {
            throw new BusinessException("Pembelian sudah dibatalkan");
        }
        if (!isCicil(pembelian.getStatusPembelian())) {
            throw new BusinessException("Hanya pembelian tempo yang dapat dibatalkan");
        }

        // Guard stok: pastikan seluruh barang masih cukup untuk dibalik. Ini menutup
        // kasus barang sudah terjual/diretur sehingga stok tak bisa dikembalikan.
        for (PembelianDetail detail : pembelian.getDetails()) {
            Barang barang = detail.getBarang();
            int stokSaatIni = barangStokService.getStok(barang.getId(), cabangId);
            if (stokSaatIni < detail.getJumlah()) {
                throw new BusinessException(
                        "Stok barang '" + detail.getNamaBarangSnapshot() + "' tidak cukup untuk dibalik (tersedia "
                                + stokSaatIni + ", perlu " + detail.getJumlah()
                                + "). Barang kemungkinan sudah terjual/diretur — gunakan menu Retur.");
            }
        }

        // Balik stok yang sempat masuk saat pembelian dibuat.
        reverseStockForPembelian(pembelian, userId, perusahaanId, cabangId);

        // Batalkan semua angsuran aktif agar riwayat konsisten (tidak lagi dihitung).
        String cicilanReason = "Pembelian dibatalkan: " + alasan;
        for (PembelianCicilan cicilan : pembelian.getCicilan()) {
            if (isCicilanActive(cicilan)) {
                cicilan.setStatus("CANCELLED");
                cicilan.setCancelledAt(LocalDateTime.now());
                cicilan.setCancelledBy(userId);
                cicilan.setCancelReason(cicilanReason);
                // Reversal mutasi kas angsuran ini.
                pembayaranService.voidByReferensi(
                        KasConstant.ReferensiTipe.CICILAN_HUTANG, cicilan.getId(), perusahaanId);
            }
        }

        pembelian.setTotalDibayar(BigDecimal.ZERO);
        pembelian.setSisaHutang(BigDecimal.ZERO);
        pembelian.setStatusPembelian("batal");
        pembelian.setCancelledAt(LocalDateTime.now());
        pembelian.setCancelledBy(userId);
        pembelian.setCancelReason(alasan);
        pembelian.setUpdatedBy(userId);

        Pembelian saved = pembelianRepository.save(pembelian);
        publishReportEvent(perusahaanId, cabangId,
                saved.getTanggalPembelian() != null ? saved.getTanggalPembelian().toLocalDate() : LocalDate.now());
        return mapToResponse(saved);
    }

    private BigDecimal fetchMasterDataValue(Long perusahaanId, String key) {
        Optional<MasterData> opt = masterDataRepository.findFirstByPerusahaanIdAndKey(perusahaanId, key);
        if (!opt.isPresent()) {
            opt = masterDataRepository.findFirstByPerusahaanIdIsNullAndKey(key);
        }
        if (opt.isPresent()) {
            try {
                return new BigDecimal(opt.get().getValue());
            } catch (NumberFormatException e) {
                log.warn("Nilai {} dari master_data tidak valid: {}", key, opt.get().getValue());
            }
        }
        return BigDecimal.ZERO;
    }

    private void processStockForPembelian(Pembelian pembelian, String referensiTipe, Long userId, Long perusahaanId,
            Long cabangId) {
        for (PembelianDetail detail : pembelian.getDetails()) {
            Barang barang = detail.getBarang();
            stokService.recordStokLog(
                    barang.getId(),
                    detail.getJumlah(),
                    null,
                    referensiTipe,
                    pembelian.getId(),
                    perusahaanId,
                    cabangId,
                    userId);
        }
    }

    /** Membalik stok yang sempat masuk dari pembelian (jumlah negatif) saat pembatalan. */
    private void reverseStockForPembelian(Pembelian pembelian, Long userId, Long perusahaanId, Long cabangId) {
        for (PembelianDetail detail : pembelian.getDetails()) {
            Barang barang = detail.getBarang();
            stokService.recordStokLog(
                    barang.getId(),
                    -detail.getJumlah(),
                    null,
                    "PEMBATALAN_PEMBELIAN",
                    pembelian.getId(),
                    perusahaanId,
                    cabangId,
                    userId);
        }
    }

    private PembelianResponse mapToResponse(Pembelian pembelian) {
        List<PembelianDetailResponse> detailResponses = pembelian.getDetails().stream()
                .map(d -> PembelianDetailResponse.builder()
                        .id(d.getId())
                        .barangId(d.getBarang().getId())
                        .kodeBarang(d.getBarang().getKodeBarang())
                        .namaBarangSnapshot(d.getNamaBarangSnapshot())
                        .hargaBeli(d.getHargaBeli())
                        .jumlah(d.getJumlah())
                        .subtotal(d.getSubtotal())
                        .hargaBarangSnapshot(d.getHargaBarangSnapshot())
                        .satuan(d.getBarang().getSatuan() != null ? d.getBarang().getSatuan().getNamaSatuan() : "-")
                        .build())
                .collect(Collectors.toList());

        List<CicilanResponse> cicilanResponses = pembelian.getCicilan().stream()
                .sorted((a, b) -> {
                    Integer ka = a.getCicilanKe() != null ? a.getCicilanKe() : 0;
                    Integer kb = b.getCicilanKe() != null ? b.getCicilanKe() : 0;
                    return ka.compareTo(kb);
                })
                .map(c -> CicilanResponse.builder()
                        .id(c.getId())
                        .tanggalCicil(c.getTanggalCicil())
                        .nominal(c.getNominal())
                        .metodePembayaran(c.getMetodePembayaran())
                        .cicilanKe(c.getCicilanKe())
                        .keterangan(c.getKeterangan())
                        .status(c.getStatus())
                        .cancelledAt(c.getCancelledAt())
                        .cancelledBy(c.getCancelledBy())
                        .cancelReason(c.getCancelReason())
                        .build())
                .collect(Collectors.toList());

        return PembelianResponse.builder()
                .id(pembelian.getId())
                .kodePembelian(pembelian.getKodePembelian())
                .supplierId(pembelian.getSupplier() != null ? pembelian.getSupplier().getId() : null)
                .supplierNama(pembelian.getSupplier() != null ? pembelian.getSupplier().getNamaSupplier() : null)
                .tanggalPembelian(pembelian.getTanggalPembelian())
                .subtotal(pembelian.getSubtotal())
                .diskon(pembelian.getDiskon())
                .persentasePajak(pembelian.getPersentasePajak())
                .nilaiPajak(pembelian.getNilaiPajak())
                // .feePlatform(pembelian.getFeePlatform())
                .totalPembelian(pembelian.getTotalPembelian())
                .pembulatan(pembelian.getPembulatan())
                .finalTotal(pembelian.getFinalTotal())
                .statusPembelian(pembelian.getStatusPembelian())
                .totalDibayar(pembelian.getTotalDibayar())
                .sisaHutang(pembelian.getSisaHutang())
                .tanggalBayar(pembelian.getTanggalBayar())
                .jatuhTempo(pembelian.getJatuhTempo())
                .cancelledAt(pembelian.getCancelledAt())
                .cancelledBy(pembelian.getCancelledBy())
                .cancelReason(pembelian.getCancelReason())
                .keterangan(pembelian.getKeterangan())
                .createdAt(pembelian.getCreatedAt())
                .updatedAt(pembelian.getUpdatedAt())
                .details(detailResponses)
                .cicilan(cicilanResponses)
                .build();
    }
}
