package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.feedback.FeedbackReportSummary;
import com.bengkel.mitra_bengkel.dto.feedback.FeedbackResponse;
import com.bengkel.mitra_bengkel.dto.feedback.ReplyFeedbackRequest;
import com.bengkel.mitra_bengkel.dto.feedback.UpdateFeedbackStatusRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.FeedbackService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
@Tag(name = "Feedback API", description = "API admin untuk mengelola feedback pelanggan")
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_FEEDBACK"})
    @Operation(summary = "Daftar feedback (pagination, ter-agregat per transaksi)")
    public ResponseEntity<BaseResponse<PaginationResponse<FeedbackResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "kategori", required = false) String kategori,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        PaginationResponse<FeedbackResponse> data = feedbackService.getAllWithPagination(
                page, perPage, search, status, kategori, cabangId, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data feedback", data));
    }

    @GetMapping("/report")
    @JwtRequired(permissions = {"MENU_FEEDBACK"})
    @Operation(summary = "Laporan feedback per cabang (filter bintang & tanggal, sort terbaru/terlama)")
    public ResponseEntity<BaseResponse<PaginationResponse<FeedbackResponse>>> report(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "cabangId", required = false) Long cabangId,
            @RequestParam(value = "bintang", required = false) Integer bintang,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            @RequestParam(value = "sort", required = false, defaultValue = "terbaru") String sort) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        LocalDateTime start = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime end = endDate == null ? null : endDate.plusDays(1).atStartOfDay();
        PaginationResponse<FeedbackResponse> data = feedbackService.getReport(
                page, perPage, cabangId, bintang, start, end, sort, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan feedback", data));
    }

    @GetMapping("/report/summary")
    @JwtRequired(permissions = {"MENU_FEEDBACK"})
    @Operation(summary = "Ringkasan laporan feedback (total, rata-rata, distribusi bintang)")
    public ResponseEntity<BaseResponse<FeedbackReportSummary>> reportSummary(
            @RequestParam(value = "cabangId", required = false) Long cabangId,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate endDate) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        LocalDateTime start = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime end = endDate == null ? null : endDate.plusDays(1).atStartOfDay();
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil ringkasan feedback",
                feedbackService.getReportSummary(cabangId, start, end, perusahaanId)));
    }

    @GetMapping("/{transaksiId}")
    @JwtRequired(permissions = {"MENU_FEEDBACK"})
    @Operation(summary = "Detail feedback per transaksi")
    public ResponseEntity<BaseResponse<FeedbackResponse>> getByTransaksi(
            @PathVariable("transaksiId") Long transaksiId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil detail feedback",
                feedbackService.getByTransaksi(transaksiId, perusahaanId)));
    }

    @PutMapping("/{transaksiId}/status")
    @JwtRequired(permissions = {"FEEDBACK_UPDATE"})
    @Operation(summary = "Ubah status feedback (OPEN/RESOLVED/CLOSED)")
    public ResponseEntity<BaseResponse<FeedbackResponse>> updateStatus(
            @PathVariable("transaksiId") Long transaksiId,
            @Valid @RequestBody UpdateFeedbackStatusRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        FeedbackResponse data = feedbackService.updateStatus(
                transaksiId, request.getStatus(), perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Status feedback berhasil diubah", data));
    }

    @PutMapping("/{transaksiId}/reply")
    @JwtRequired(permissions = {"FEEDBACK_UPDATE"})
    @Operation(summary = "Balas feedback pelanggan")
    public ResponseEntity<BaseResponse<FeedbackResponse>> reply(
            @PathVariable("transaksiId") Long transaksiId,
            @Valid @RequestBody ReplyFeedbackRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        FeedbackResponse data = feedbackService.reply(
                transaksiId, request.getBalasan(), perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Balasan berhasil dikirim", data));
    }

    @DeleteMapping("/{transaksiId}")
    @JwtRequired(permissions = {"FEEDBACK_DELETE"})
    @Operation(summary = "Hapus feedback per transaksi")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable("transaksiId") Long transaksiId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        feedbackService.delete(transaksiId, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Feedback berhasil dihapus", null));
    }

    private <T> ResponseEntity<BaseResponse<T>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
    }
}
