package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.PembayaranService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pembayaran")
@RequiredArgsConstructor
@Tag(name = "Pembayaran API", description = "Payment Engine — histori & pembatalan")
public class PembayaranController {

    private final PembayaranService pembayaranService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_KAS_BANK", "MUTASI_KAS_VIEW"})
    public ResponseEntity<BaseResponse<PaginationResponse<PembayaranResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "referensiTipe", required = false) String referensiTipe,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "search", required = false) String search) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data pembayaran",
                pembayaranService.getAll(page, perPage, referensiTipe, status, search, perusahaanId)));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_KAS_BANK", "MUTASI_KAS_VIEW"})
    public ResponseEntity<BaseResponse<PembayaranResponse>> getById(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil pembayaran",
                pembayaranService.getById(id, perusahaanId)));
    }

    @PostMapping("/{id}/void")
    @JwtRequired(permissions = {"PEMBAYARAN_VOID"})
    public ResponseEntity<BaseResponse<PembayaranResponse>> voidPembayaran(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        pembayaranService.voidPembayaran(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Pembayaran berhasil dibatalkan",
                pembayaranService.getById(id, perusahaanId)));
    }
}
