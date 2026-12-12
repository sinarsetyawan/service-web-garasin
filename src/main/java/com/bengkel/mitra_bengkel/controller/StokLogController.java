package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.stoklog.StokLogResponse;
import com.bengkel.mitra_bengkel.service.StokLogService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stok-log")
@RequiredArgsConstructor
@Tag(name = "Stok Log API", description = "API untuk melihat riwayat perubahan stok barang")
public class StokLogController {

    private static final Logger log = LoggerFactory.getLogger(StokLogController.class);
    private final StokLogService stokLogService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_BARANG_STOK_LOG"})
    @Operation(summary = "Mengambil riwayat stok log dengan pagination",
               description = "Endpoint untuk mengambil histori perubahan stok barang")
    public ResponseEntity<BaseResponse<PaginationResponse<StokLogResponse>>> getStokLog(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "kodeBarang", required = false) String kodeBarang,
            @RequestParam(value = "tipe", required = false) String tipe,
            @RequestParam(value = "referensiTipe", required = false) String referensiTipe,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getStokLog - page: {}, perPage: {}, kodeBarang: {}, tipe: {}, referensiTipe: {}, startDate: {}, endDate: {}, perusahaanId: {}",
                page, perPage, kodeBarang, tipe, referensiTipe, startDate, endDate, perusahaanId);

        PaginationResponse<StokLogResponse> result = stokLogService.getAllStokLogWithPagination(
                page, perPage, kodeBarang, tipe, referensiTipe, startDate, endDate, perusahaanId, cabangId);

        log.info("Response getStokLog: {} data ditemukan", result.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data stok log", result));
    }
}
