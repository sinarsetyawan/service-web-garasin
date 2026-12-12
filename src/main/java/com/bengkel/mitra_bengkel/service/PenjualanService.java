package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.penjualan.*;
import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.event.ReportRecomputeEvent;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.*;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PenjualanService {

    private static final Logger log = LoggerFactory.getLogger(PenjualanService.class);
    private final PenjualanRepository penjualanRepository;
    private final PelangganRepository pelangganRepository;
    private final MasterDataRepository masterDataRepository;
    private final com.bengkel.mitra_bengkel.service.NomorTransaksiService nomorTransaksiService;
    private final com.bengkel.mitra_bengkel.repository.CabangRepository cabangRepository;
    private final BarangRepository barangRepository;
    private final StokService stokService;
    private final BarangStokService barangStokService;
    private final ApplicationEventPublisher eventPublisher;
    private final PembayaranService pembayaranService;
    private final NotificationService notificationService;

    private void publishReportEvent(Long perusahaanId, Long cabangId, LocalDate... dates) {
        if (perusahaanId == null || dates == null) return;
        eventPublisher.publishEvent(ReportRecomputeEvent.of(perusahaanId, cabangId, dates));
    }

    public PaginationResponse<PenjualanResponse> getAllPenjualanWithPagination(int page, int perPage,
            String search, String status,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId) {
        log.info(
                "Mengambil penjualan with pagination - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}",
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
        Page<Penjualan> penjualanPage = penjualanRepository.findAllWithPagination(perusahaanId, cabangId, search,
                status, startLocalDate, endLocalDate, pageable);

        List<PenjualanResponse> data = penjualanPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<PenjualanResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(penjualanPage.getTotalElements())
                .totalPages(penjualanPage.getTotalPages())
                .hasNext(penjualanPage.hasNext())
                .hasPrevious(penjualanPage.hasPrevious())
                .build();
    }

    public PenjualanResponse getPenjualanById(Long id, Long perusahaanId) {
        Penjualan penjualan = penjualanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Penjualan tidak ditemukan"));
        if (!penjualan.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Penjualan tidak ditemukan");
        }
        return mapToResponse(penjualan);
    }

    public PenjualanResponse savePenjualan(CreatePenjualanRequest request, Long perusahaanId, Long cabangId) {
        log.info("Menyimpan penjualan baru untuk pelanggan: {}", request.getPelangganId());

        Long userId = JwtContext.getCurrentUserId();

        Pelanggan pelanggan = pelangganRepository.findById(request.getPelangganId().intValue())
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        Penjualan penjualan = new Penjualan();
        penjualan.setPelanggan(pelanggan);
        if ("lunas".equalsIgnoreCase(penjualan.getStatusPembayaran())) {
            penjualan.setTanggalBayar(LocalDateTime.now());
        }
        penjualan.setMetodeBayar(request.getMetodeBayar());
        penjualan.setNominalDiterima(
                request.getNominalDiterima() != null ? request.getNominalDiterima() : BigDecimal.ZERO);
        penjualan.setStatusPembayaran(
                request.getStatusPembayaran() != null ? request.getStatusPembayaran() : "belum_lunas");
        penjualan.setKeterangan(request.getKeterangan());

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        penjualan.setPerusahaan(perusahaan);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);
        penjualan.setCabang(cabang);

        BigDecimal subtotal = BigDecimal.ZERO;
        java.util.List<PenjualanDetail> details = new java.util.ArrayList<>();

        for (CreatePenjualanDetailRequest detailReq : request.getDetails()) {
            Barang barang = barangRepository
                    .findByIdAndPerusahaanId(detailReq.getBarangId(), perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Barang dengan ID " + detailReq.getBarangId() + " tidak ditemukan"));

            int stokTersedia = barangStokService.getStok(barang.getId(), cabangId);
            if (detailReq.getJumlah() > stokTersedia) {
                throw new BusinessException("Stok barang " + barang.getNamaBarang() + " tidak mencukupi (Tersedia: "
                        + stokTersedia + ")");
            }

            BigDecimal hargaJual = barangStokService.resolveHargaJual(barang, cabangId);
            BigDecimal hargaBeli = barangStokService.resolveHargaBeli(barang, cabangId);

            PenjualanDetail detail = new PenjualanDetail();
            detail.setPenjualan(penjualan);
            detail.setBarang(barang);
            detail.setNamaBarangSnapshot(barangStokService.resolveNama(barang, cabangId));
            detail.setJumlah(detailReq.getJumlah());

            detail.setHargaBarangSnapshot(hargaJual);
            detail.setHargaBeliBarangSnapshot(hargaBeli != null ? hargaBeli : BigDecimal.ZERO);

            BigDecimal detailTotal = hargaJual.multiply(new BigDecimal(detailReq.getJumlah()));
            detail.setTotalHarga(detailTotal);

            detail.setCreatedBy(userId);
            detail.setPerusahaan(perusahaan);
            detail.setCabang(cabang);

            subtotal = subtotal.add(detailTotal);
            details.add(detail);
        }

        penjualan.setSubtotalPenjualan(subtotal);

        // Discount logic
        BigDecimal diskonPersen = BigDecimal.ZERO;
        BigDecimal diskonAmount = BigDecimal.ZERO;

        if (request.getDiskonPersen() != null && request.getDiskonPersen().compareTo(BigDecimal.ZERO) > 0) {
            diskonPersen = request.getDiskonPersen();
            diskonAmount = subtotal.multiply(diskonPersen).divide(new BigDecimal(100), 2,
                    java.math.RoundingMode.HALF_UP);
        } else if (request.getDiskon() != null) {
            diskonAmount = request.getDiskon();
        }

        calculateAndApplyFinancials(penjualan, subtotal, diskonPersen, diskonAmount, perusahaanId);

        penjualan.setCreatedBy(userId);

        // Generate noFaktur
        Cabang cabangEntity = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        String generatedKode = nomorTransaksiService.generateKode(
                perusahaanId,
                cabangId,
                "PJ",
                cabangEntity.getKodeCabang());

        penjualan.setNoFaktur(generatedKode);
        penjualan.setPenjualanDetails(details);

        Penjualan savedPenjualan = penjualanRepository.save(penjualan);

        if ("lunas".equalsIgnoreCase(savedPenjualan.getStatusPembayaran())) {
            processStockForPenjualan(savedPenjualan, "PENGURANGAN_PENJUALAN", userId, perusahaanId, cabangId);
            postPembayaranPenjualan(savedPenjualan, request.getAkunKasId(), perusahaanId, cabangId);
            notificationService.notifyPenjualanLunas(savedPenjualan);
        }

        publishReportEvent(perusahaanId, cabangId,
                savedPenjualan.getCreatedAt() != null ? savedPenjualan.getCreatedAt().toLocalDate() : LocalDate.now());
        return mapToResponse(savedPenjualan);
    }

    private void processStockForPenjualan(Penjualan penjualan, String referensiTipe, Long userId, Long perusahaanId,
            Long cabangId) {
        for (PenjualanDetail detail : penjualan.getPenjualanDetails()) {
            Barang barang = detail.getBarang();
            stokService.recordStokLog(
                    barang.getId(),
                    -detail.getJumlah(),
                    null,
                    referensiTipe,
                    penjualan.getId(),
                    perusahaanId,
                    cabangId,
                    userId);
        }
    }

    public PenjualanResponse updatePenjualan(Long id, UpdatePenjualanRequest request, Long perusahaanId,
            Long cabangId) {
        log.info("Mengupdate penjualan ID: {}", id);

        Long userId = JwtContext.getCurrentUserId();
        Penjualan penjualan = penjualanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Penjualan tidak ditemukan"));

        if ("lunas".equalsIgnoreCase(penjualan.getStatusPembayaran())) {
            throw new BusinessException("Penjualan yang sudah lunas tidak dapat diubah");
        }

        if (request.getPelangganId() != null) {
            Pelanggan pelanggan = pelangganRepository.findById(request.getPelangganId().intValue())
                    .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));
            penjualan.setPelanggan(pelanggan);
        }

        if (request.getMetodeBayar() != null)
            penjualan.setMetodeBayar(request.getMetodeBayar());
        if (request.getNominalDiterima() != null)
            penjualan.setNominalDiterima(request.getNominalDiterima());
        if (request.getStatusPembayaran() != null)
            penjualan.setStatusPembayaran(request.getStatusPembayaran());
        if (request.getKeterangan() != null)
            penjualan.setKeterangan(request.getKeterangan());

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        penjualan.setPerusahaan(perusahaan);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);
        penjualan.setCabang(cabang);

        BigDecimal subtotal = BigDecimal.ZERO;

        if (request.getDetails() != null && !request.getDetails().isEmpty()) {
            penjualan.getPenjualanDetails().clear();
            java.util.List<PenjualanDetail> details = new java.util.ArrayList<>();

            for (CreatePenjualanDetailRequest detailReq : request.getDetails()) {
                Barang barang = barangRepository
                        .findByIdAndPerusahaanId(detailReq.getBarangId(), perusahaanId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Barang dengan ID " + detailReq.getBarangId() + " tidak ditemukan"));

                int stokTersedia = barangStokService.getStok(barang.getId(), cabangId);
                if (detailReq.getJumlah() > stokTersedia) {
                    throw new BusinessException("Stok barang " + barang.getNamaBarang() + " tidak mencukupi (Tersedia: "
                            + stokTersedia + ")");
                }

                BigDecimal hargaJual = barangStokService.resolveHargaJual(barang, cabangId);
                BigDecimal hargaBeli = barangStokService.resolveHargaBeli(barang, cabangId);

                PenjualanDetail detail = new PenjualanDetail();
                detail.setPenjualan(penjualan);
                detail.setBarang(barang);
                detail.setNamaBarangSnapshot(barangStokService.resolveNama(barang, cabangId));
                detail.setJumlah(detailReq.getJumlah());
                detail.setHargaBarangSnapshot(hargaJual);
                detail.setHargaBeliBarangSnapshot(hargaBeli != null ? hargaBeli : BigDecimal.ZERO);

                BigDecimal detailTotal = hargaJual.multiply(new BigDecimal(detailReq.getJumlah()));
                detail.setTotalHarga(detailTotal);

                detail.setCreatedBy(userId);
                detail.setUpdatedBy(userId);
                detail.setPerusahaan(perusahaan);
                detail.setCabang(cabang);

                subtotal = subtotal.add(detailTotal);
                details.add(detail);
            }
            penjualan.getPenjualanDetails().addAll(details);
        } else {
            subtotal = penjualan.getSubtotalPenjualan() != null ? penjualan.getSubtotalPenjualan()
                    : BigDecimal.ZERO;
        }

        penjualan.setSubtotalPenjualan(subtotal);

        // Discount logic
        BigDecimal diskonPersen = BigDecimal.ZERO;
        BigDecimal diskonAmount = BigDecimal.ZERO;

        if (request.getDiskonPersen() != null && request.getDiskonPersen().compareTo(BigDecimal.ZERO) > 0) {
            diskonPersen = request.getDiskonPersen();
            diskonAmount = subtotal.multiply(diskonPersen).divide(new BigDecimal(100), 2,
                    java.math.RoundingMode.HALF_UP);
        } else if (request.getDiskon() != null) {
            diskonAmount = request.getDiskon();
        } else {
            diskonPersen = penjualan.getDiskonPersen() != null ? penjualan.getDiskonPersen() : BigDecimal.ZERO;
            diskonAmount = penjualan.getDiskon() != null ? penjualan.getDiskon() : BigDecimal.ZERO;
        }

        calculateAndApplyFinancials(penjualan, subtotal, diskonPersen, diskonAmount, perusahaanId);

        penjualan.setUpdatedBy(userId);

        Penjualan updatedPenjualan = penjualanRepository.save(penjualan);

        if ("lunas".equalsIgnoreCase(updatedPenjualan.getStatusPembayaran())) {
            processStockForPenjualan(updatedPenjualan, "PENGURANGAN_PENJUALAN", userId, perusahaanId, cabangId);
            postPembayaranPenjualan(updatedPenjualan, request.getAkunKasId(), perusahaanId, cabangId);
            notificationService.notifyPenjualanLunas(updatedPenjualan);
        }

        publishReportEvent(perusahaanId, cabangId,
                updatedPenjualan.getCreatedAt() != null ? updatedPenjualan.getCreatedAt().toLocalDate() : LocalDate.now());
        return mapToResponse(updatedPenjualan);
    }

    /** Catat pembayaran penjualan ke payment engine → mutasi kas (arah MASUK). */
    private void postPembayaranPenjualan(Penjualan penjualan, Long akunKasIdReq, Long perusahaanId, Long cabangId) {
        pembayaranService.postSatuMetode(
                com.bengkel.mitra_bengkel.constant.KasConstant.ReferensiTipe.PENJUALAN,
                penjualan.getId(),
                com.bengkel.mitra_bengkel.constant.KasConstant.Arah.MASUK,
                penjualan.getFinalTotal(),
                penjualan.getMetodeBayar(),
                akunKasIdReq,
                "Penjualan " + penjualan.getNoFaktur(),
                perusahaanId,
                cabangId);
    }

    public Boolean deletePenjualan(Long id, Long perusahaanId, Long cabangId) {
        log.info("Menghapus penjualan ID: {}", id);

        Penjualan penjualan = penjualanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Penjualan tidak ditemukan"));
        if ("lunas".equals(penjualan.getStatusPembayaran())) {
            throw new BusinessException("Penjualan yang sudah lunas tidak dapat dihapus");
        }
        // Check tenancy if needed
        LocalDate tanggal = penjualan.getCreatedAt() != null ? penjualan.getCreatedAt().toLocalDate() : null;
        penjualanRepository.delete(penjualan);
        publishReportEvent(perusahaanId, cabangId, tanggal);
        return true;
    }

    private BigDecimal fetchMasterDataValue(Long perusahaanId, String key) {
        return masterDataRepository.findFirstByPerusahaanIdAndKey(perusahaanId, key)
                .or(() -> masterDataRepository.findFirstByPerusahaanIdIsNullAndKey(key))
                .map(MasterData::getValue)
                .map(BigDecimal::new)
                .orElse(BigDecimal.ZERO);
    }

    private void calculateAndApplyFinancials(Penjualan penjualan, BigDecimal subtotal, BigDecimal diskonPersen,
            BigDecimal diskonAmount, Long perusahaanId) {
        penjualan.setSubtotalPenjualan(subtotal);
        penjualan.setDiskonPersen(diskonPersen);
        penjualan.setDiskon(diskonAmount);

        BigDecimal nominalPromo = penjualan.getNominalPromo() != null ? penjualan.getNominalPromo() : BigDecimal.ZERO;
        BigDecimal base = subtotal.subtract(diskonAmount).subtract(nominalPromo);

        // Pajak
        BigDecimal pajakPersenValue = fetchMasterDataValue(perusahaanId, "pajak");
        penjualan.setPajakPersen(pajakPersenValue);
        BigDecimal nilaiPajak = base.multiply(pajakPersenValue)
                .divide(new BigDecimal(100), 2, java.math.RoundingMode.HALF_UP);
        penjualan.setNilaiPajak(nilaiPajak);

        // Fee Platform
        BigDecimal feePlatformValue = fetchMasterDataValue(perusahaanId, "fee_platform");
        penjualan.setFeePlatform(feePlatformValue);

        // Final Calculation
        BigDecimal totalFinal = base.add(nilaiPajak).add(feePlatformValue);
        penjualan.setTotalPenjualan(totalFinal);

        // Rounding
        BigDecimal finalTotal = totalFinal.divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(100));
        BigDecimal pembulatanAmount = finalTotal.subtract(totalFinal);
        penjualan.setFinalTotal(finalTotal);
        penjualan.setPembulatan(pembulatanAmount);

        // Lunas Validation
        if ("lunas".equalsIgnoreCase(penjualan.getStatusPembayaran()) &&
                (penjualan.getNominalDiterima() == null || penjualan.getNominalDiterima().compareTo(finalTotal) < 0)) {
            throw new BusinessException("Nominal diterima harus lebih besar atau sama dengan total penjualan");
        }

        // Kembalian
        BigDecimal kembalian = (penjualan.getNominalDiterima() != null ? penjualan.getNominalDiterima()
                : BigDecimal.ZERO)
                .subtract(finalTotal);
        penjualan.setKembalian(kembalian.compareTo(BigDecimal.ZERO) > 0 ? kembalian : BigDecimal.ZERO);
    }

    private PenjualanResponse mapToResponse(Penjualan p) {
        List<PenjualanDetailResponse> detailResponses = p.getPenjualanDetails() != null
                ? p.getPenjualanDetails().stream()
                        .map(d -> PenjualanDetailResponse.builder()
                                .id(d.getId())
                                .barangId(d.getBarang().getId())
                                .kodeBarang(d.getBarang().getKodeBarang())
                                .namaBarangSnapshot(d.getNamaBarangSnapshot())
                                .jumlah(d.getJumlah())
                                .totalHarga(d.getTotalHarga())
                                .hargaBarangSnapshot(d.getHargaBarangSnapshot())
                                .build())
                        .collect(Collectors.toList())
                : new java.util.ArrayList<>();

        return PenjualanResponse.builder()
                .id(p.getId())
                .noFaktur(p.getNoFaktur())
                .tanggalBayar(p.getTanggalBayar())
                .pelangganId(p.getPelanggan() != null ? p.getPelanggan().getId().longValue() : null)
                .pelangganNama(p.getPelanggan() != null ? p.getPelanggan().getNama() : null)
                .pelangganHp(p.getPelanggan() != null ? p.getPelanggan().getNoHp() : null)
                .pelangganEmail(p.getPelanggan() != null ? p.getPelanggan().getEmail() : null)
                .pelangganAlamat(p.getPelanggan() != null ? p.getPelanggan().getAlamat() : null)
                .totalPenjualan(p.getTotalPenjualan())
                .pembulatan(p.getPembulatan())
                .finalTotal(p.getFinalTotal())
                .feePlatform(p.getFeePlatform())
                .pajakPersen(p.getPajakPersen())
                .nilaiPajak(p.getNilaiPajak())
                .diskonPersen(p.getDiskonPersen())
                .diskon(p.getDiskon())
                .promoId(p.getPromoId())
                .promoKode(p.getPromoKode())
                .promoNama(p.getPromoNama())
                .nominalPromo(p.getNominalPromo())
                .metodeBayar(p.getMetodeBayar())
                .nominalDiterima(p.getNominalDiterima())
                .subtotalPenjualan(p.getSubtotalPenjualan())
                .kembalian(p.getKembalian())
                .statusPembayaran(p.getStatusPembayaran())
                .keterangan(p.getKeterangan())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .details(detailResponses)
                .build();
    }
}
