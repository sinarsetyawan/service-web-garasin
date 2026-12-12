package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.penjualan.CreatePenjualanRequest;
import com.bengkel.mitra_bengkel.dto.penjualan.PenjualanResponse;
import com.bengkel.mitra_bengkel.dto.penjualan.UpdatePenjualanRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.PenjualanService;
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
@RequestMapping("/api/penjualan")
@RequiredArgsConstructor
@Tag(name = "Penjualan API", description = "API untuk mengelola data penjualan bengkel")
public class PenjualanController {

    private static final Logger log = LoggerFactory.getLogger(PenjualanController.class);
    private final PenjualanService penjualanService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_TRANSAKSI_PENJUALAN"})
    @Operation(summary = "Mengambil semua data penjualan dengan pagination", description = "Endpoint untuk mengambil semua data penjualan dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<PenjualanResponse>>> getAllPenjualan(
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

        log.info(
                "Request getAllPenjualan - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}, cabangId: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
        PaginationResponse<PenjualanResponse> paginationResponse = penjualanService
                .getAllPenjualanWithPagination(page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
        log.info("Response getAllPenjualan: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data penjualan", paginationResponse));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_TRANSAKSI_PENJUALAN"})
    @Operation(summary = "Mengambil penjualan berdasarkan ID")
    public ResponseEntity<BaseResponse<PenjualanResponse>> getPenjualanById(
            @Parameter(description = "ID penjualan", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getPenjualanById - id: {}, perusahaanId: {}", id, perusahaanId);
        PenjualanResponse response = penjualanService.getPenjualanById(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil penjualan", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"TRANSAKSI_CREATE"})
    @Operation(summary = "Menambah penjualan baru", description = "Endpoint untuk membuat penjualan baru ke database")
    public ResponseEntity<BaseResponse<PenjualanResponse>> createPenjualan(
            @Parameter(description = "Data penjualan baru", required = true) @Valid @RequestBody CreatePenjualanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createPenjualan payload: {}", request);
        PenjualanResponse response = penjualanService.savePenjualan(request, perusahaanId, cabangId);

        log.info("Response createPenjualan: Penjualan berhasil dibuat");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah penjualan baru", response));
    }

    @PostMapping("/update-penjualan")
    @JwtRequired(permissions = {"TRANSAKSI_UPDATE"})
    @Operation(summary = "Mengupdate penjualan", description = "Endpoint untuk mengupdate data penjualan berdasarkan ID")
    public ResponseEntity<BaseResponse<PenjualanResponse>> updatePenjualan(
            @Parameter(description = "Data penjualan yang akan diupdate", required = true) @Valid @RequestBody UpdatePenjualanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updatePenjualan - id: {}, payload: {}", id, request);
        PenjualanResponse response = penjualanService.updatePenjualan(id, request, perusahaanId, cabangId);

        log.info("Response updatePenjualan: Penjualan berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate penjualan", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"TRANSAKSI_DELETE"})
    @Operation(summary = "Menghapus penjualan", description = "Endpoint untuk menghapus penjualan berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deletePenjualan(
            @Parameter(description = "ID penjualan", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deletePenjualan - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = penjualanService.deletePenjualan(id, perusahaanId, cabangId);
        if (deleted) {
            log.info("Response deletePenjualan: berhasil menghapus penjualan");
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus penjualan", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Penjualan tidak ditemukan"));
        }
    }
}
