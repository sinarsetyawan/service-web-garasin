package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.refund.CreateTransaksiRefundRequest;
import com.bengkel.mitra_bengkel.dto.refund.TransaksiRefundResponse;
import com.bengkel.mitra_bengkel.dto.refund.UpdateTransaksiRefundRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.TransaksiRefundService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/refund")
@RequiredArgsConstructor
@Tag(name = "Transaksi Refund API", description = "API untuk mengelola refund transaksi bengkel")
public class TransaksiRefundController {

    private static final Logger log = LoggerFactory.getLogger(TransaksiRefundController.class);
    private final TransaksiRefundService transaksiRefundService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_PENGEMBALIAN_REFUND"})
    @Operation(summary = "Mengambil semua data refund dengan pagination dan filter")
    public ResponseEntity<BaseResponse<PaginationResponse<TransaksiRefundResponse>>> getAllRefund(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getAllRefund - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}, cabangId: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
        try {
            PaginationResponse<TransaksiRefundResponse> result = transaksiRefundService
                    .getAllRefundWithPagination(page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data refund", result));
        } catch (Exception e) {
            log.error("Error getAllRefund: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.error("Terjadi kesalahan server", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_PENGEMBALIAN_REFUND"})
    @Operation(summary = "Mengambil refund berdasarkan ID")
    public ResponseEntity<BaseResponse<TransaksiRefundResponse>> getRefundById(
            @Parameter(description = "ID refund", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getRefundById - id: {}", id);
        TransaksiRefundResponse response = transaksiRefundService.getRefundById(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil refund", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"REFUND_CREATE"})
    @Operation(summary = "Membuat refund baru")
    public ResponseEntity<BaseResponse<TransaksiRefundResponse>> createRefund(
            @Parameter(description = "Data refund baru", required = true) @Valid @RequestBody CreateTransaksiRefundRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createRefund - transaksiId: {}", request.getTransaksiId());
        TransaksiRefundResponse response = transaksiRefundService.saveRefund(request, perusahaanId, cabangId);
        log.info("Response createRefund: berhasil dibuat (kodeRefund={})", response.getKodeRefund());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil membuat refund baru", response));
    }

    @PostMapping("/update-refund")
    @JwtRequired(permissions = {"REFUND_CREATE"})
    @Operation(summary = "Mengupdate refund (hanya saat status draft)")
    public ResponseEntity<BaseResponse<TransaksiRefundResponse>> updateRefund(
            @Parameter(description = "Data refund yang diupdate", required = true) @Valid @RequestBody UpdateTransaksiRefundRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request updateRefund - id: {}", request.getId());
        TransaksiRefundResponse response = transaksiRefundService.updateRefund(request.getId(), request,
                perusahaanId, cabangId);
        log.info("Response updateRefund: berhasil diupdate (kodeRefund={})", response.getKodeRefund());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate refund", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"REFUND_CREATE"})
    @Operation(summary = "Membatalkan refund (soft cancel)")
    public ResponseEntity<BaseResponse<Void>> deleteRefund(
            @Parameter(description = "ID refund", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteRefund - id: {}", id);
        Boolean deleted = transaksiRefundService.deleteRefund(id, perusahaanId);
        if (deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil membatalkan refund", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Refund tidak ditemukan"));
        }
    }
}
