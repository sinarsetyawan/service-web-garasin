package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kas.ArusKasSummaryResponse;
import com.bengkel.mitra_bengkel.dto.kas.MutasiKasResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.MutasiKasQueryService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mutasi-kas")
@RequiredArgsConstructor
@Tag(name = "Mutasi Kas API", description = "Ledger arus kas & ringkasan saldo")
public class MutasiKasController {

    private final MutasiKasQueryService mutasiKasQueryService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MUTASI_KAS_VIEW", "MENU_KAS_BANK"})
    public ResponseEntity<BaseResponse<PaginationResponse<MutasiKasResponse>>> getMutasi(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "akunKasId", required = false) Long akunKasId,
            @RequestParam(value = "kategoriKasId", required = false) Long kategoriKasId,
            @RequestParam(value = "arah", required = false) String arah,
            @RequestParam(value = "referensiTipe", required = false) String referensiTipe,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil mutasi kas",
                mutasiKasQueryService.getMutasi(page, perPage, akunKasId, kategoriKasId, arah, referensiTipe,
                        status, startDate, endDate, perusahaanId)));
    }

    @GetMapping("/summary")
    @JwtRequired(permissions = {"MUTASI_KAS_VIEW", "MENU_KAS_BANK"})
    public ResponseEntity<BaseResponse<ArusKasSummaryResponse>> getSummary(
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil ringkasan arus kas",
                mutasiKasQueryService.getSummary(startDate, endDate, perusahaanId)));
    }
}
