package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.constant.PromoTargetType;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.refund.CreateTransaksiRefundRequest;
import com.bengkel.mitra_bengkel.dto.refund.TransaksiRefundResponse;
import com.bengkel.mitra_bengkel.dto.refund.UpdateTransaksiRefundRequest;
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
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TransaksiRefundService {

    private static final Logger log = LoggerFactory.getLogger(TransaksiRefundService.class);

    private final TransaksiRefundRepository transaksiRefundRepository;
    private final TransaksiRepository transaksiRepository;
    private final TransaksiRefundDetailRepository transaksiRefundDetailRepository;
    private final NomorTransaksiService nomorTransaksiService;
    private final CabangRepository cabangRepository;
    private final MasterDataRepository masterDataRepository;
    private final StokService stokService;
    private final ApplicationEventPublisher eventPublisher;
    private final PromoRepository promoRepository;
    private final PembayaranService pembayaranService;

    private void publishReportEvent(Long perusahaanId, Long cabangId, LocalDate... dates) {
        if (perusahaanId == null || dates == null) return;
        eventPublisher.publishEvent(ReportRecomputeEvent.of(perusahaanId, cabangId, dates));
    }

    static class ProcessedRefundDetails {
        BigDecimal subTotal;
        List<TransaksiRefundDetail> details;

        ProcessedRefundDetails(BigDecimal subTotal, List<TransaksiRefundDetail> details) {
            this.subTotal = subTotal;
            this.details = details;
        }
    }

    // ───────────── READ ALL ─────────────

    public PaginationResponse<TransaksiRefundResponse> getAllRefundWithPagination(
            int page, int perPage, String search, String status,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId) {

        log.info("Mengambil data refund - page:{}, perPage:{}, search:{}, status:{}, startDate:{}, endDate:{}",
                page, perPage, search, status, startDate, endDate);

        String searchPattern = null;
        if (search != null && !search.trim().isEmpty()) {
            String trimmedSearch = search.trim();
            if (trimmedSearch.length() < 3) {
                log.warn("Search string terlalu pendek: '{}' - minimum 3 karakter diperlukan", trimmedSearch);
                throw new BusinessException("Minimal 3 karakter untuk pencarian");
            }
            searchPattern = trimmedSearch + "%";
        }

        String validatedStatus = null;
        if (status != null && !status.trim().isEmpty()) {
            validatedStatus = status.trim();
        }

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                LocalDate parsedDate = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE);
                startDateTime = parsedDate.atStartOfDay();
                log.debug("Parsed startDate: {} -> {}", startDate, startDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format startDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", startDate);
                throw new BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }

        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                LocalDate parsedDate = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE);
                endDateTime = parsedDate.atTime(LocalTime.MAX);
                log.debug("Parsed endDate: {} -> {}", endDate, endDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format endDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", endDate);
                throw new BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }

        if (startDateTime != null && endDateTime != null && startDateTime.isAfter(endDateTime)) {
            log.warn("startDate tidak boleh lebih besar dari endDate: {} > {}", startDateTime, endDateTime);
            throw new BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<TransaksiRefund> refundPage = transaksiRefundRepository.findAllWithPagination(
                perusahaanId, cabangId, searchPattern, validatedStatus, startDateTime, endDateTime, pageable);

        List<TransaksiRefundResponse> data = refundPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<TransaksiRefundResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(refundPage.getTotalElements())
                .totalPages(refundPage.getTotalPages())
                .hasNext(refundPage.hasNext())
                .hasPrevious(refundPage.hasPrevious())
                .build();
    }

    // ───────────── READ BY ID ─────────────

    public TransaksiRefundResponse getRefundById(Long id, Long perusahaanId) {
        TransaksiRefund refund = transaksiRefundRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Refund tidak ditemukan"));
        if (!refund.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Refund tidak ditemukan");
        }
        return mapToResponse(refund);
    }

    // ───────────── SAVE ─────────────

    public TransaksiRefundResponse saveRefund(CreateTransaksiRefundRequest request,
            Long perusahaanId, Long cabangId) {
        log.info("Membuat refund untuk transaksi ID: {}", request.getTransaksiId());

        Long userId = JwtContext.getCurrentUserId();

        // Validate transaksi
        Transaksi transaksi = transaksiRepository.findById(request.getTransaksiId())
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if (!transaksi.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Transaksi tidak ditemukan");
        }

        if (!"lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            throw new BusinessException("Hanya transaksi yang sudah lunas yang dapat direfund");
        }

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);

        // Check how many refunds already exist for this transaction
        long existingRefundCount = transaksiRefundRepository.countByTransaksiId(request.getTransaksiId());
        boolean isFirstRefund = existingRefundCount == 0;

        // Build refund header
        TransaksiRefund refund = new TransaksiRefund();
        refund.setTransaksi(transaksi);
        refund.setMetodePengembalian(request.getMetodePengembalian());
        refund.setAlasan(request.getAlasan());
        refund.setStatus("draft");
        refund.setCreatedBy(userId);
        refund.setPerusahaan(perusahaan);
        refund.setCabang(cabang);

        ProcessedRefundDetails processed = processRefundDetails(request.getDetails(), transaksi, refund, null);
        BigDecimal subTotalRefund = processed.subTotal;
        List<TransaksiRefundDetail> detailList = processed.details;

        // Calculate totals
        // Potongan: persen (dihitung dari subtotal) atau nominal — selaras retur.
        BigDecimal persenRefundPotongan = BigDecimal.ZERO;
        BigDecimal totalRefundPotongan = BigDecimal.ZERO;
        if (request.getPersenRefundPotongan() != null
                && request.getPersenRefundPotongan().compareTo(BigDecimal.ZERO) > 0) {
            persenRefundPotongan = request.getPersenRefundPotongan();
            totalRefundPotongan = subTotalRefund.multiply(persenRefundPotongan)
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        } else if (request.getTotalRefundPotongan() != null) {
            totalRefundPotongan = request.getTotalRefundPotongan();
        }

        // For first refund: include discount and tax. For subsequent refunds: exclude
        // both
        BigDecimal totalDiskonRefund = BigDecimal.ZERO;
        BigDecimal totalPajakRefund = BigDecimal.ZERO;

        BigDecimal selisihPembulatan = BigDecimal.ZERO;
        BigDecimal totalBiayaFinal = BigDecimal.ZERO;

        if (isFirstRefund) {
            totalDiskonRefund = transaksi.getDiskon() != null ? transaksi.getDiskon() : BigDecimal.ZERO;
            BigDecimal pajakPersen = fetchMasterDataValue(perusahaanId, "pajak");
            BigDecimal pajakAsli = subTotalRefund.subtract(totalDiskonRefund).multiply(pajakPersen)
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);

            BigDecimal pajakFloor = new BigDecimal(pajakAsli.toBigInteger());
            selisihPembulatan = pajakAsli.subtract(pajakFloor);
            totalPajakRefund = pajakFloor;
            log.info(
                    "Refund pertama untuk transaksi: pajak dan diskon dikembalikan (pajak: {} → floor: {}, selisih: {})",
                    pajakAsli, pajakFloor, selisihPembulatan);
        } else {
            log.info("Refund berikutnya untuk transaksi: pajak dan diskon tidak dikembalikan");
        }

        // ── Promo proporsional: porsi promo transaksi yang menempel pada item refund ──
        BigDecimal nominalPromoRefund = computePromoRefund(transaksi, detailList, perusahaanId, refund);

        BigDecimal totalRefund = subTotalRefund.subtract(totalDiskonRefund)
                .add(totalPajakRefund)
                .subtract(totalRefundPotongan)
                .subtract(nominalPromoRefund);

        if (totalRefund.compareTo(BigDecimal.ZERO) < 0) {
            totalRefund = BigDecimal.ZERO;
        }

        totalBiayaFinal = totalRefund;

        refund.setSubTotalRefund(subTotalRefund);
        refund.setTotalRefundPotongan(totalRefundPotongan);
        refund.setPersenRefundPotongan(persenRefundPotongan);
        refund.setTotalRefund(totalRefund);
        refund.setTotalPajakRefund(totalPajakRefund);
        refund.setTotalDiskonRefund(totalDiskonRefund);
        refund.setSelisihPembulatan(selisihPembulatan);
        refund.setTotalBiayaFinal(totalBiayaFinal);
        refund.setNominalPromoRefund(nominalPromoRefund);
        refund.getDetails().addAll(detailList);

        // Generate kode refund
        Cabang cabangEntity = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        String kodeRefund = nomorTransaksiService.generateKode(perusahaanId, cabangId, "RF",
                cabangEntity.getKodeCabang());
        refund.setKodeRefund(kodeRefund);

        TransaksiRefund saved = transaksiRefundRepository.save(refund);
        log.info("Refund berhasil dibuat: {} (Ref. Transaksi: {})", saved.getKodeRefund(),
                transaksi.getKodeTransaksi());
        publishReportEvent(perusahaanId, cabangId,
                saved.getCreatedAt() != null ? saved.getCreatedAt().toLocalDate() : LocalDate.now());
        return mapToResponse(saved);
    }

    // ───────────── UPDATE ─────────────

    public TransaksiRefundResponse updateRefund(Long id, UpdateTransaksiRefundRequest request,
            Long perusahaanId, Long cabangId) {
        log.info("Mengupdate refund ID: {}", id);
        Long userId = JwtContext.getCurrentUserId();

        TransaksiRefund refund = transaksiRefundRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Refund tidak ditemukan"));

        if (!refund.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Refund tidak ditemukan");
        }

        if (!"draft".equalsIgnoreCase(refund.getStatus())) {
            throw new BusinessException("Hanya refund dengan status 'draft' yang dapat diubah");
        }

        Transaksi transaksi = refund.getTransaksi();

        // Determine if this is first refund (excluding current refund being updated)
        long otherRefundCount = transaksiRefundRepository.countByTransaksiIdAndIdNot(transaksi.getId(), id);
        boolean isFirstRefund = otherRefundCount == 0;

        if (request.getMetodePengembalian() != null)
            refund.setMetodePengembalian(request.getMetodePengembalian());
        if (request.getAlasan() != null)
            refund.setAlasan(request.getAlasan());

        boolean isTransitionToLunas = false;
        if (request.getStatus() != null) {
            if ("lunas".equalsIgnoreCase(request.getStatus()) && !"lunas".equalsIgnoreCase(refund.getStatus())) {
                isTransitionToLunas = true;
            }
            refund.setStatus(request.getStatus().toLowerCase());
        }

        refund.setUpdatedAt(LocalDateTime.now());
        refund.setUpdatedBy(userId);

        refund.getDetails().clear();

        ProcessedRefundDetails processed = processRefundDetails(request.getDetails(), transaksi, refund, id);
        BigDecimal subTotalRefund = processed.subTotal;
        List<TransaksiRefundDetail> detailList = processed.details;

        // Potongan: persen (dihitung dari subtotal) atau nominal — selaras retur.
        BigDecimal persenRefundPotongan = BigDecimal.ZERO;
        BigDecimal totalRefundPotongan = BigDecimal.ZERO;
        if (request.getPersenRefundPotongan() != null
                && request.getPersenRefundPotongan().compareTo(BigDecimal.ZERO) > 0) {
            persenRefundPotongan = request.getPersenRefundPotongan();
            totalRefundPotongan = subTotalRefund.multiply(persenRefundPotongan)
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        } else if (request.getTotalRefundPotongan() != null) {
            totalRefundPotongan = request.getTotalRefundPotongan();
        }

        // For first refund: include discount and tax. For subsequent refunds: exclude
        // both
        BigDecimal totalDiskonRefund = BigDecimal.ZERO;
        BigDecimal totalPajakRefund = BigDecimal.ZERO;
        BigDecimal selisihPembulatan = BigDecimal.ZERO;
        BigDecimal totalBiayaFinal = BigDecimal.ZERO;

        if (isFirstRefund) {
            totalDiskonRefund = transaksi.getDiskon() != null ? transaksi.getDiskon() : BigDecimal.ZERO;
            BigDecimal pajakPersen = fetchMasterDataValue(perusahaanId, "pajak");
            BigDecimal pajakAsli = subTotalRefund.multiply(pajakPersen)
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);

            BigDecimal pajakFloor = new BigDecimal(pajakAsli.toBigInteger());
            selisihPembulatan = pajakAsli.subtract(pajakFloor);
            totalPajakRefund = pajakFloor;
            log.info("Refund pertama: pajak dan diskon dikembalikan (pajak: {} → floor: {}, selisih: {})", pajakAsli,
                    pajakFloor, selisihPembulatan);
        } else {
            log.info("Refund berikutnya: pajak dan diskon tidak dikembalikan");
        }

        // ── Promo proporsional: porsi promo transaksi yang menempel pada item refund ──
        BigDecimal nominalPromoRefund = computePromoRefund(transaksi, detailList, perusahaanId, refund);

        BigDecimal totalRefund = subTotalRefund.subtract(totalDiskonRefund)
                .add(totalPajakRefund)
                .subtract(totalRefundPotongan)
                .subtract(nominalPromoRefund);

        if (totalRefund.compareTo(BigDecimal.ZERO) < 0) {
            totalRefund = BigDecimal.ZERO;
        }

        totalBiayaFinal = totalRefund;

        refund.setSubTotalRefund(subTotalRefund);
        refund.setTotalRefundPotongan(totalRefundPotongan);
        refund.setPersenRefundPotongan(persenRefundPotongan);
        refund.setTotalRefund(totalRefund);
        refund.setTotalPajakRefund(totalPajakRefund);
        refund.setTotalDiskonRefund(totalDiskonRefund);
        refund.setSelisihPembulatan(selisihPembulatan);
        refund.setTotalBiayaFinal(totalBiayaFinal);
        refund.setNominalPromoRefund(nominalPromoRefund);
        refund.getDetails().addAll(detailList);

        // If transitioning to 'lunas', record stock return
        if (isTransitionToLunas) {
            log.info("Status refund menjadi 'lunas', mencatat pengembalian stok...");
            for (TransaksiRefundDetail detail : refund.getDetails()) {
                if ("barang".equalsIgnoreCase(detail.getTipeItem()) && detail.getTransaksiBarang() != null) {
                    stokService.recordStokLog(
                            detail.getTransaksiBarang().getBarang().getId(),
                            detail.getQty(), // Positive quantity for return (IN)
                            null,
                            "REFUND",
                            refund.getId(),
                            perusahaanId,
                            cabangId,
                            userId);
                }
            }
        }

        TransaksiRefund updated = transaksiRefundRepository.save(refund);
        log.info("Refund berhasil diupdate: {} (Ref. Transaksi: {})", updated.getKodeRefund(),
                transaksi.getKodeTransaksi());

        // Saat refund menjadi lunas, catat pengeluaran dana ke payment engine → mutasi kas (KELUAR).
        if (isTransitionToLunas) {
            BigDecimal total = updated.getTotalBiayaFinal();
            if (total != null && total.signum() > 0) {
                pembayaranService.postSatuMetode(
                        com.bengkel.mitra_bengkel.constant.KasConstant.ReferensiTipe.REFUND,
                        updated.getId(),
                        com.bengkel.mitra_bengkel.constant.KasConstant.Arah.KELUAR,
                        total,
                        updated.getMetodePengembalian(),
                        request.getAkunKasId(),
                        "Refund " + updated.getKodeRefund(),
                        perusahaanId,
                        cabangId);
            }
        }

        publishReportEvent(perusahaanId, cabangId,
                updated.getCreatedAt() != null ? updated.getCreatedAt().toLocalDate() : LocalDate.now());
        return mapToResponse(updated);
    }

    // ───────────── DELETE (soft) ─────────────

    public Boolean deleteRefund(Long id, Long perusahaanId) {
        log.info("Menghapus refund ID: {}", id);
        TransaksiRefund refund = transaksiRefundRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Refund tidak ditemukan"));
        if (!refund.getPerusahaan().getId().equals(perusahaanId)) {
            throw new ResourceNotFoundException("Refund tidak ditemukan");
        }

        if ("lunas".equalsIgnoreCase(refund.getStatus())) {
            throw new BusinessException("Refund dengan status 'lunas' tidak dapat dihapus");
        }
        LocalDate tanggal = refund.getCreatedAt() != null ? refund.getCreatedAt().toLocalDate() : null;
        Long cabangId = refund.getCabang() != null ? refund.getCabang().getId() : null;
        transaksiRefundRepository.delete(refund);
        log.info("Refund berhasil dihapus: {}", refund.getKodeRefund());
        publishReportEvent(perusahaanId, cabangId, tanggal);
        return true;
    }

    // ───────────── HELPERS ─────────────

    /**
     * Porsi promo transaksi yang menempel pada item yang direfund, proporsional
     * terhadap nominal promo asli sesuai jenis/target promo. Juga menyimpan
     * snapshot promoId & promoNama pada refund bila promo ada.
     */
    private BigDecimal computePromoRefund(Transaksi transaksi, List<TransaksiRefundDetail> detailList,
            Long perusahaanId, TransaksiRefund refund) {
        Long promoId = transaksi.getPromoId();
        BigDecimal nominalPromo = transaksi.getNominalPromo();
        if (promoId == null || nominalPromo == null || nominalPromo.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        Promo promo = promoRepository.findByIdAndPerusahaanId(promoId, perusahaanId).orElse(null);
        if (promo == null) {
            return BigDecimal.ZERO;
        }

        List<PromoProrateUtil.QItem> original = new ArrayList<>();
        for (TransaksiBarang tb : transaksi.getTransaksiBarangList()) {
            BigDecimal harga = tb.getHargaBarangSnapshot() != null ? tb.getHargaBarangSnapshot() : BigDecimal.ZERO;
            BigDecimal sub = harga.multiply(BigDecimal.valueOf(tb.getJumlah() != null ? tb.getJumlah() : 0));
            original.add(new PromoProrateUtil.QItem(PromoTargetType.PRODUCT,
                    tb.getBarang() != null ? tb.getBarang().getId() : null, sub));
        }
        for (TransaksiLayanan tl : transaksi.getTransaksiLayananList()) {
            BigDecimal harga = tl.getHargaLayananSnapshot() != null ? tl.getHargaLayananSnapshot() : BigDecimal.ZERO;
            original.add(new PromoProrateUtil.QItem(PromoTargetType.SERVICE,
                    tl.getLayanan() != null ? tl.getLayanan().getId() : null, harga));
        }

        List<PromoProrateUtil.QItem> refunded = new ArrayList<>();
        for (TransaksiRefundDetail d : detailList) {
            if ("layanan".equalsIgnoreCase(d.getTipeItem())) {
                Long refId = d.getTransaksiLayanan() != null && d.getTransaksiLayanan().getLayanan() != null
                        ? d.getTransaksiLayanan().getLayanan().getId()
                        : null;
                refunded.add(new PromoProrateUtil.QItem(PromoTargetType.SERVICE, refId, d.getSubtotal()));
            } else {
                Long refId = d.getTransaksiBarang() != null && d.getTransaksiBarang().getBarang() != null
                        ? d.getTransaksiBarang().getBarang().getId()
                        : null;
                refunded.add(new PromoProrateUtil.QItem(PromoTargetType.PRODUCT, refId, d.getSubtotal()));
            }
        }

        refund.setPromoId(promoId);
        refund.setPromoNama(transaksi.getPromoNama());
        return PromoProrateUtil.prorate(promo, nominalPromo, original, refunded);
    }

    private ProcessedRefundDetails processRefundDetails(
            List<CreateTransaksiRefundRequest.RefundDetailItem> items,
            Transaksi transaksi,
            TransaksiRefund refund,
            Long refundIdToExclude) {

        BigDecimal subTotal = BigDecimal.ZERO;
        List<TransaksiRefundDetail> detailList = new ArrayList<>();

        for (CreateTransaksiRefundRequest.RefundDetailItem item : items) {
            String tipeItem = item.getTipeItem();

            if ("barang".equalsIgnoreCase(tipeItem)) {
                if (item.getTransaksiBarangId() == null) {
                    throw new BusinessException("transaksiBarangId wajib diisi untuk tipe item 'barang'");
                }

                TransaksiBarang tb = transaksi.getTransaksiBarangList().stream()
                        .filter(b -> b.getId().equals(item.getTransaksiBarangId()))
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "TransaksiBarang ID " + item.getTransaksiBarangId()
                                        + " tidak ditemukan pada transaksi ini"));

                int qtyRefund = item.getQty() != null ? item.getQty() : 1;
                if (qtyRefund > tb.getJumlah()) {
                    throw new BusinessException(
                            "Jumlah refund (" + qtyRefund + ") melebihi jumlah item (" + tb.getJumlah()
                                    + ") untuk barang: " + tb.getNamaBarangSnapshot());
                }

                int totalAlreadyRefunded = refundIdToExclude == null
                        ? transaksiRefundDetailRepository.sumQtyByTransaksiBarangId(item.getTransaksiBarangId())
                        : transaksiRefundDetailRepository.sumQtyByTransaksiBarangIdExcludingRefund(
                                item.getTransaksiBarangId(), refundIdToExclude);

                if (totalAlreadyRefunded + qtyRefund > tb.getJumlah()) {
                    throw new BusinessException(
                            "Total refund untuk barang '" + tb.getNamaBarangSnapshot()
                                    + "' sudah mencapai jumlah maksimal (" + tb.getJumlah()
                                    + "). Ref. Transaksi: " + transaksi.getKodeTransaksi()
                                    + " (sudah di-refund: " + totalAlreadyRefunded + " item)");
                }

                BigDecimal harga = tb.getHargaBarangSnapshot() != null ? tb.getHargaBarangSnapshot()
                        : BigDecimal.ZERO;
                BigDecimal itemSubtotal = harga.multiply(BigDecimal.valueOf(qtyRefund));

                TransaksiRefundDetail detail = new TransaksiRefundDetail();
                detail.setRefund(refund);
                detail.setTransaksiBarang(tb);
                detail.setNamaItem(tb.getNamaBarangSnapshot());
                detail.setTipeItem("barang");
                detail.setQty(qtyRefund);
                detail.setHarga(harga);
                detail.setSubtotal(itemSubtotal);
                detail.setDiskon(BigDecimal.ZERO);
                detail.setPajak(BigDecimal.ZERO);

                subTotal = subTotal.add(itemSubtotal);
                detailList.add(detail);

            } else if ("layanan".equalsIgnoreCase(tipeItem)) {
                if (item.getTransaksiLayananId() == null) {
                    throw new BusinessException("transaksiLayananId wajib diisi untuk tipe item 'layanan'");
                }

                TransaksiLayanan tl = transaksi.getTransaksiLayananList().stream()
                        .filter(l -> l.getId().equals(item.getTransaksiLayananId()))
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "TransaksiLayanan ID " + item.getTransaksiLayananId()
                                        + " tidak ditemukan pada transaksi ini"));

                boolean alreadyRefunded = refundIdToExclude == null
                        ? transaksiRefundDetailRepository.existsByTransaksiLayananId(item.getTransaksiLayananId())
                        : transaksiRefundDetailRepository.existsByTransaksiLayananIdExcludingRefund(
                                item.getTransaksiLayananId(), refundIdToExclude);

                if (alreadyRefunded) {
                    throw new BusinessException(
                            "Layanan '" + tl.getNamaLayananSnapshot() + "' sudah pernah direfund. "
                                    + "Ref. Transaksi: " + transaksi.getKodeTransaksi());
                }

                BigDecimal harga = tl.getHargaLayananSnapshot() != null ? tl.getHargaLayananSnapshot()
                        : BigDecimal.ZERO;

                TransaksiRefundDetail detail = new TransaksiRefundDetail();
                detail.setRefund(refund);
                detail.setTransaksiLayanan(tl);
                detail.setNamaItem(tl.getNamaLayananSnapshot());
                detail.setTipeItem("layanan");
                detail.setQty(1);
                detail.setHarga(harga);
                detail.setSubtotal(harga);
                detail.setDiskon(BigDecimal.ZERO);
                detail.setPajak(BigDecimal.ZERO);

                subTotal = subTotal.add(harga);
                detailList.add(detail);

            } else {
                throw new BusinessException(
                        "Tipe item tidak valid: " + tipeItem + ". Harus 'barang' atau 'layanan'");
            }
        }

        return new ProcessedRefundDetails(subTotal, detailList);
    }

    private BigDecimal fetchMasterDataValue(Long perusahaanId, String key) {
        java.util.Optional<MasterData> opt = masterDataRepository.findFirstByPerusahaanIdAndKey(perusahaanId, key);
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

    // ───────────── MAPPER ─────────────

    private TransaksiRefundResponse mapToResponse(TransaksiRefund r) {
        List<TransaksiRefundResponse.TransaksiRefundDetailResponse> detailResponses = r.getDetails() != null
                ? r.getDetails().stream()
                        .map(d -> TransaksiRefundResponse.TransaksiRefundDetailResponse.builder()
                                .id(d.getId())
                                .transaksiBarangId(
                                        d.getTransaksiBarang() != null ? d.getTransaksiBarang().getId() : null)
                                .transaksiLayananId(
                                        d.getTransaksiLayanan() != null ? d.getTransaksiLayanan().getId() : null)
                                .namaItem(d.getNamaItem())
                                .tipeItem(d.getTipeItem())
                                .qty(d.getQty())
                                .harga(d.getHarga())
                                .subtotal(d.getSubtotal())
                                .diskon(d.getDiskon())
                                .pajak(d.getPajak())
                                .build())
                        .collect(Collectors.toList())
                : new ArrayList<>();

        return TransaksiRefundResponse.builder()
                .id(r.getId())
                .transaksiId(r.getTransaksi() != null ? r.getTransaksi().getId() : null)
                .kodeTransaksi(r.getTransaksi() != null ? r.getTransaksi().getKodeTransaksi() : null)
                .kodeRefund(r.getKodeRefund())
                .subTotalRefund(r.getSubTotalRefund())
                .totalRefundPotongan(r.getTotalRefundPotongan())
                .persenRefundPotongan(r.getPersenRefundPotongan())
                .totalPajakRefund(r.getTotalPajakRefund())
                .totalDiskonRefund(r.getTotalDiskonRefund())
                .selisihPembulatan(r.getSelisihPembulatan())
                .totalBiayaFinal(r.getTotalBiayaFinal())
                .totalRefund(r.getTotalRefund())
                .promoId(r.getPromoId())
                .promoNama(r.getPromoNama())
                .nominalPromoRefund(r.getNominalPromoRefund())
                .metodePengembalian(r.getMetodePengembalian())
                .alasan(r.getAlasan())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .createdBy(r.getCreatedBy())
                .perusahaanId(r.getPerusahaan() != null ? r.getPerusahaan().getId() : null)
                .cabangId(r.getCabang() != null ? r.getCabang().getId() : null)
                .details(detailResponses)
                .build();
    }
}
