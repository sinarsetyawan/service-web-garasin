package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.retur.CreateReturRequest;
import com.bengkel.mitra_bengkel.dto.retur.ReturResponse;
import com.bengkel.mitra_bengkel.dto.retur.UpdateReturRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.ReturService;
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
@RequestMapping("/api/retur")
@RequiredArgsConstructor
@Tag(name = "Retur API", description = "API untuk mengelola retur barang bengkel")
public class ReturController {

    private static final Logger log = LoggerFactory.getLogger(ReturController.class);
    private final ReturService returService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_PENGEMBALIAN_RETUR"})
    @Operation(summary = "Mengambil semua data retur dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<ReturResponse>>> getAllRetur(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "tipeRetur", required = false) String tipeRetur,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getAllRetur - page: {}, perPage: {}, search: {}, status: {}, tipeRetur: {}, perusahaanId: {}, cabangId: {}",
                page, perPage, search, status, tipeRetur, perusahaanId, cabangId);

        PaginationResponse<ReturResponse> result = returService
                .getAllReturWithPagination(page, perPage, search, status, tipeRetur, startDate, endDate, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data retur", result));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_PENGEMBALIAN_RETUR"})
    @Operation(summary = "Mengambil retur berdasarkan ID")
    public ResponseEntity<BaseResponse<ReturResponse>> getReturById(
            @Parameter(description = "ID retur", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getReturById - id: {}", id);
        ReturResponse response = returService.getReturById(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil retur", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"RETUR_CREATE"})
    @Operation(summary = "Membuat retur baru")
    public ResponseEntity<BaseResponse<ReturResponse>> createRetur(
            @Parameter(description = "Data retur baru", required = true) @Valid @RequestBody CreateReturRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createRetur - tipeRetur: {}, referensiId: {}",
                request.getTipeRetur(), request.getReferensiId());
        ReturResponse response = returService.saveRetur(request, perusahaanId, cabangId);
        log.info("Response createRetur: berhasil dibuat (id={})", response.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil membuat retur baru", response));
    }

    @PostMapping("/update-retur")
    @JwtRequired(permissions = {"RETUR_CREATE"})
    @Operation(summary = "Mengupdate retur (hanya saat status pending)")
    public ResponseEntity<BaseResponse<ReturResponse>> updateRetur(
            @Parameter(description = "Data retur yang diupdate", required = true) @Valid @RequestBody UpdateReturRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request updateRetur - id: {}", request.getId());
        ReturResponse response = returService.updateRetur(request.getId(), request, perusahaanId, cabangId);
        log.info("Response updateRetur: berhasil diupdate (id={})", response.getId());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate retur", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"RETUR_CREATE"})
    @Operation(summary = "Membatalkan retur (soft cancel)")
    public ResponseEntity<BaseResponse<Void>> deleteRetur(
            @Parameter(description = "ID retur", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteRetur - id: {}", id);
        Boolean deleted = returService.deleteRetur(id, perusahaanId);
        if (deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil membatalkan retur", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Retur tidak ditemukan"));
        }
    }
}