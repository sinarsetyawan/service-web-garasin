package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanPlatformDetailResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.PaymentSessionResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanPlatformResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.UpdateTagihanPlatformRequest;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.TagihanPlatform;
import com.bengkel.mitra_bengkel.entity.TagihanPlatformDetail;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.TagihanPlatformDetailRepository;
import com.bengkel.mitra_bengkel.repository.TagihanPlatformRepository;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class TagihanPlatformService {

    private static final Logger log = LoggerFactory.getLogger(TagihanPlatformService.class);

    /** Metode pembayaran yang boleh dikunci dari client. Selain ini → semua metode (null). */
    private static final Set<String> ALLOWED_PAYMENT_METHODS = Set.of("qris", "va");

    /** Status tagihan yang dianggap belum lunas. */
    private static final List<String> UNPAID_STATUSES = List.of("pending", "overdue");

    private final TagihanPlatformRepository tagihanPlatformRepository;
    private final TagihanPlatformDetailRepository tagihanPlatformDetailRepository;
    private final PerusahaanRepository perusahaanRepository;
    private final PlatformLifecycleService platformLifecycleService;
    private final IPaymuService iPaymuService;

    @Transactional(readOnly = true)
    public PaginationResponse<TagihanPlatformResponse> getAllTagihanWithPagination(
            int page, int perPage,
            String status, Integer periodeBulan, Integer periodeTahun,
            String startDate, String endDate,
            Long perusahaanId) {

        String validatedStatus = (status != null && !status.trim().isEmpty()) ? status.trim() : null;

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                startDateTime = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE).atStartOfDay();
                log.debug("Parsed startDate: {} -> {}", startDate, startDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format startDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", startDate);
                throw new BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                endDateTime = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE).atTime(LocalTime.MAX);
                log.debug("Parsed endDate: {} -> {}", endDate, endDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format endDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", endDate);
                throw new BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (startDateTime != null && endDateTime != null && startDateTime.isAfter(endDateTime)) {
            throw new BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());

        Page<TagihanPlatform> tagihanPage = tagihanPlatformRepository.findAllWithFilter(
                perusahaanId, validatedStatus, periodeBulan, periodeTahun,
                startDateTime, endDateTime, pageable);

        List<TagihanPlatformResponse> data = tagihanPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();

        log.info("getAllTagihanWithPagination: {} data ditemukan (page {}/{})",
                data.size(), page, tagihanPage.getTotalPages());

        return PaginationResponse.<TagihanPlatformResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(tagihanPage.getTotalElements())
                .totalPages(tagihanPage.getTotalPages())
                .hasNext(tagihanPage.hasNext())
                .hasPrevious(tagihanPage.hasPrevious())
                .build();
    }

    @Transactional(readOnly = true)
    public TagihanPlatformResponse getTagihanById(Long id, Long perusahaanId) {
        TagihanPlatform tagihan = tagihanPlatformRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Tagihan platform tidak ditemukan"));

        TagihanPlatformResponse response = mapToResponse(tagihan);

        List<TagihanPlatformDetail> details = tagihanPlatformDetailRepository.findByTagihanPlatformId(id);
        List<TagihanPlatformDetailResponse> detailResponses = details.stream()
                .map(this::mapToDetailResponse)
                .toList();
        response.setDetails(detailResponses);

        return response;
    }

    public TagihanPlatformResponse updateTagihan(Long id, UpdateTagihanPlatformRequest request, Long perusahaanId) {
        Long userId = JwtContext.getCurrentUserId();

        TagihanPlatform tagihan = tagihanPlatformRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Tagihan platform tidak ditemukan"));

        if ("paid".equalsIgnoreCase(tagihan.getStatus())) {
            throw new BusinessException("Tagihan yang sudah lunas tidak dapat diubah");
        }

        String newStatus = request.getStatus().trim().toLowerCase();
        tagihan.setStatus(newStatus);

        if ("paid".equalsIgnoreCase(newStatus)) {
            markAsPaid(tagihan);
        }
        if (request.getIpaymuReference() != null) {
            tagihan.setIpaymuReference(request.getIpaymuReference());
        }
        if (request.getPaymentUrl() != null) {
            tagihan.setPaymentUrl(request.getPaymentUrl());
        }
        tagihan.setUpdatedBy(userId);

        TagihanPlatform updated = tagihanPlatformRepository.save(tagihan);
        log.info("Tagihan platform diupdate: id={}, status={}", id, newStatus);
        return mapToResponse(updated);
    }

    public Boolean deleteTagihan(Long id, Long perusahaanId) {
        TagihanPlatform tagihan = tagihanPlatformRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElse(null);

        if (tagihan == null) {
            return false;
        }

        if ("paid".equalsIgnoreCase(tagihan.getStatus())) {
            throw new BusinessException("Tagihan yang sudah lunas tidak dapat dihapus");
        }

        tagihanPlatformRepository.delete(tagihan);
        log.info("Tagihan platform dihapus: id={}", id);
        return true;
    }

    /**
     * Buat (atau gunakan ulang) sesi pembayaran iPaymu untuk sebuah tagihan.
     */
    public PaymentSessionResponse createPayment(Long id, Long perusahaanId, String paymentMethod) {
        TagihanPlatform tagihan = tagihanPlatformRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Tagihan platform tidak ditemukan"));

        if ("paid".equalsIgnoreCase(tagihan.getStatus())) {
            throw new BusinessException("Tagihan ini sudah lunas");
        }

        // Validasi metode dari client: hanya nilai yang di-whitelist; selain itu = semua metode.
        String method = null;
        if (paymentMethod != null && !paymentMethod.isBlank()) {
            method = paymentMethod.trim().toLowerCase();
            if (!ALLOWED_PAYMENT_METHODS.contains(method)) {
                throw new BusinessException("Metode pembayaran tidak didukung: " + paymentMethod);
            }
        }

        IPaymuService.PaymentSession session = iPaymuService.createPayment(tagihan, method);
        tagihan.setIpaymuReference(session.sessionId());
        tagihan.setPaymentUrl(session.url());
        tagihanPlatformRepository.save(tagihan);
        log.info("Sesi pembayaran iPaymu dibuat untuk tagihan id={}, invoice={}", id, tagihan.getInvoiceNumber());

        return PaymentSessionResponse.builder()
                .paymentUrl(session.url())
                .ipaymuReference(session.sessionId())
                .build();
    }

    /**
     * Proses notifikasi (webhook) iPaymu. Identitas pembayaran diverifikasi ke iPaymu
     * sebelum status diubah. Aman dipanggil berulang (idempotent).
     *
     * @param trxId       trx_id dari callback (untuk verifikasi ke iPaymu)
     * @param referenceId reference_id (= invoiceNumber) dari callback
     * @param sid         SessionID dari callback (fallback pencarian tagihan)
     */
    public void handlePaymentCallback(String trxId, String referenceId, String sid) {
        TagihanPlatform tagihan = null;
        if (referenceId != null && !referenceId.isBlank()) {
            tagihan = tagihanPlatformRepository.findByInvoiceNumber(referenceId).orElse(null);
        }
        if (tagihan == null && sid != null && !sid.isBlank()) {
            tagihan = tagihanPlatformRepository.findByIpaymuReference(sid).orElse(null);
        }
        if (tagihan == null) {
            log.warn("Callback iPaymu: tagihan tidak ditemukan (refId={}, sid={})", referenceId, sid);
            return;
        }
        if ("paid".equalsIgnoreCase(tagihan.getStatus())) {
            log.info("Callback iPaymu: tagihan id={} sudah lunas, diabaikan", tagihan.getId());
            return;
        }

        if (trxId == null || trxId.isBlank()) {
            log.warn("Callback iPaymu tanpa trx_id untuk tagihan id={}, diabaikan", tagihan.getId());
            return;
        }

        IPaymuService.TransactionStatus status = iPaymuService.checkTransaction(trxId);
        if (!status.success()) {
            log.info("Callback iPaymu: transaksi trxId={} belum berhasil (status={}), tagihan id={} tidak diubah",
                    trxId, status.statusDesc(), tagihan.getId());
            return;
        }

        // Cocokkan nominal terverifikasi dengan tagihan; tolak bila tidak sama (anti underpayment).
        BigDecimal expected = tagihan.getTotalFeePlatform() != null
                ? tagihan.getTotalFeePlatform().setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal paid = status.amount() != null
                ? status.amount().setScale(0, RoundingMode.HALF_UP) : null;
        if (paid == null || expected.compareTo(paid) != 0) {
            log.warn("Callback iPaymu: nominal tidak cocok tagihan id={} (expected={}, paid={}), tidak ditandai lunas",
                    tagihan.getId(), expected, paid);
            return;
        }

        tagihan.setStatus("paid");
        // Simpan metode & channel aktual dari sumber terverifikasi (checkTransaction).
        if (status.via() != null && !status.via().isBlank()) {
            tagihan.setPaymentMethod(status.via());
        }
        if (status.channel() != null && !status.channel().isBlank()) {
            tagihan.setPaymentChannel(status.channel());
        }
        markAsPaid(tagihan);
        tagihanPlatformRepository.save(tagihan);
        log.info("Callback iPaymu: tagihan id={} ({}) ditandai LUNAS", tagihan.getId(), tagihan.getInvoiceNumber());
    }

    /**
     * Lunasi seluruh tagihan tertunggak (pending/overdue) milik sebuah perusahaan.
     * Dipakai SuperAdmin saat mengaktifkan kembali tenant secara manual, mis. setelah
     * pembayaran di luar iPaymu. Reaktivasi perusahaan menjadi tanggung jawab pemanggil
     * (lihat PerusahaanService#activatePerusahaan) agar tidak dilakukan berulang kali.
     *
     * @return jumlah tagihan yang ditandai lunas
     */
    public int markAllUnpaidAsPaid(Long perusahaanId) {
        Long userId = JwtContext.getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        List<TagihanPlatform> unpaid = tagihanPlatformRepository
                .findByPerusahaanIdAndStatusIn(perusahaanId, UNPAID_STATUSES);

        for (TagihanPlatform tagihan : unpaid) {
            tagihan.setStatus("paid");
            tagihan.setPaidAt(now);
            tagihan.setUpdatedBy(userId);
        }
        tagihanPlatformRepository.saveAll(unpaid);

        log.info("{} tagihan tertunggak perusahaan id={} ditandai LUNAS oleh SuperAdmin (userId={})",
                unpaid.size(), perusahaanId, userId);
        return unpaid.size();
    }

    /**
     * Tandai tagihan lunas: set paidAt & reaktivasi perusahaan terkait.
     * Pemanggil bertanggung jawab men-set status="paid" dan menyimpan entity.
     */
    private void markAsPaid(TagihanPlatform tagihan) {
        tagihan.setPaidAt(LocalDateTime.now());

        // Reaktivasi perusahaan: kembali ACTIVE & kosongkan jadwal cascade
        Perusahaan perusahaan = tagihan.getPerusahaan();
        if (perusahaan != null) {
            platformLifecycleService.activate(perusahaan);
            perusahaanRepository.save(perusahaan);
            log.info("Perusahaan ID: {} diaktifkan kembali setelah tagihan {} dibayar.",
                    perusahaan.getId(), tagihan.getInvoiceNumber());
        }
    }

    private TagihanPlatformResponse mapToResponse(TagihanPlatform t) {
        return TagihanPlatformResponse.builder()
                .id(t.getId())
                .perusahaanId(t.getPerusahaan() != null ? t.getPerusahaan().getId() : null)
                .periodeBulan(t.getPeriodeBulan())
                .periodeTahun(t.getPeriodeTahun())
                .totalTransaksi(t.getTotalTransaksi())
                .totalFeePlatform(t.getTotalFeePlatform())
                .status(t.getStatus())
                .invoiceNumber(t.getInvoiceNumber())
                .ipaymuReference(t.getIpaymuReference())
                .paymentUrl(t.getPaymentUrl())
                .paymentMethod(t.getPaymentMethod())
                .paymentChannel(t.getPaymentChannel())
                .jatuhTempo(t.getJatuhTempo())
                .createdAt(t.getCreatedAt())
                .paidAt(t.getPaidAt())
                .createdBy(t.getCreatedBy())
                .updatedBy(t.getUpdatedBy())
                .build();
    }

    private TagihanPlatformDetailResponse mapToDetailResponse(TagihanPlatformDetail d) {
        return TagihanPlatformDetailResponse.builder()
                .id(d.getId())
                .cabangId(d.getCabang() != null ? d.getCabang().getId() : null)
                .kodeCabang(d.getCabang() != null ? d.getCabang().getKodeCabang() : null)
                .namaCabang(d.getCabang() != null ? d.getCabang().getNamaCabang() : null)
                .statusTransaksi(d.getStatusTransaksi())
                .jumlahTransaksi(d.getJumlahTransaksi())
                .totalPembayaran(d.getTotalPembayaran())
                .feePlatform(d.getFeePlatform())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
