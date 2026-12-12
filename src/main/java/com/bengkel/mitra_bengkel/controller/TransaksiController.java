package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.transaksi.CreateTransaksiRequest;
import com.bengkel.mitra_bengkel.dto.transaksi.UpdateTransaksiRequest;
import com.bengkel.mitra_bengkel.dto.transaksi.UpdateStatusServisRequest;
import com.bengkel.mitra_bengkel.dto.transaksi.TransaksiResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.TransaksiService;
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
@RequestMapping("/api/transaksi")
@RequiredArgsConstructor
@Tag(name = "Transaksi API", description = "API untuk mengelola transaksi layanan dan barang bengkel")
public class TransaksiController {

    private static final Logger log = LoggerFactory.getLogger(TransaksiController.class);
    private final TransaksiService transaksiService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_TRANSAKSI_SERVICE"})
    @Operation(summary = "Mengambil semua data transaksi dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<TransaksiResponse>>> getAllTransaksi(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "statusPembayaran", required = false) String statusPembayaran,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info(
                "Request getAllTransaksi - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}, cabangId: {}, statusPembayaran: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId, cabangId, statusPembayaran);
        try {
            PaginationResponse<TransaksiResponse> result = transaksiService
                    .getAllTransaksiWithPagination(page, perPage, search, status, startDate, endDate, perusahaanId,
                            cabangId, statusPembayaran);
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data transaksi", result));
        } catch (Exception e) {
            log.error("Error getAllTransaksi: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.error("Terjadi kesalahan server", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_TRANSAKSI_SERVICE"})
    @Operation(summary = "Mengambil transaksi berdasarkan ID")
    public ResponseEntity<BaseResponse<TransaksiResponse>> getTransaksiById(
            @Parameter(description = "ID transaksi", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getTransaksiById - id: {}", id);
        TransaksiResponse response = transaksiService.getTransaksiById(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil transaksi", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"TRANSAKSI_CREATE"})
    @Operation(summary = "Membuat transaksi baru")
    public ResponseEntity<BaseResponse<TransaksiResponse>> createTransaksi(
            @Parameter(description = "Data transaksi baru", required = true) @Valid @RequestBody CreateTransaksiRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createTransaksi - pelangganId: {}", request.getPelangganId());
        TransaksiResponse response = transaksiService.saveTransaksi(request, perusahaanId, cabangId);
        log.info("Response createTransaksi: berhasil dibuat (kodeTransaksi={})", response.getKodeTransaksi());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil membuat transaksi baru", response));
    }

    @PostMapping("/update-transaksi")
    @JwtRequired(permissions = {"TRANSAKSI_UPDATE"})
    @Operation(summary = "Mengupdate transaksi")
    public ResponseEntity<BaseResponse<TransaksiResponse>> updateTransaksi(
            @Parameter(description = "Data transaksi yang akan diupdate", required = true) @Valid @RequestBody UpdateTransaksiRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updateTransaksi - id: {}", id);
        TransaksiResponse response = transaksiService.updateTransaksi(id, request, perusahaanId,
                cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate transaksi", response));
    }

    @PostMapping("/{id}/status-servis")
    @JwtRequired(permissions = {"TRANSAKSI_STATUS_UPDATE"})
    @Operation(summary = "Mengubah status pengerjaan & keterangan servis (mekanik)")
    public ResponseEntity<BaseResponse<TransaksiResponse>> updateStatusServis(
            @Parameter(description = "ID transaksi", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody UpdateStatusServisRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request updateStatusServis - id: {}, status: {}", id, request.getStatusServis());
        TransaksiResponse response = transaksiService.updateStatusServis(id, request, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengubah status servis", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"TRANSAKSI_DELETE"})
    @Operation(summary = "Menghapus transaksi")
    public ResponseEntity<BaseResponse<Void>> deleteTransaksi(
            @Parameter(description = "ID transaksi", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteTransaksi - id: {}", id);
        Boolean deleted = transaksiService.deleteTransaksi(id, perusahaanId);
        if (deleted) {
            return ResponseEntity
                    .ok(BaseResponse.success("Berhasil mengubah status transaksi menjadi dibatalkan", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Transaksi tidak ditemukan"));
        }
    }
}