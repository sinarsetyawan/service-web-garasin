package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.transaksi.TransaksiLayananHistoryResponse;
import com.bengkel.mitra_bengkel.service.TransaksiLayananService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transaksi-layanan")
@RequiredArgsConstructor
@Tag(name = "Transaksi Layanan API", description = "Riwayat baris layanan transaksi (transaksi_layanan)")
public class TransaksiLayananController {

    private final TransaksiLayananService transaksiLayananService;
    private final TenantResolver tenantResolver;

    @GetMapping("/history")
    @JwtRequired(permissions = {"MENU_LAYANAN"})
    @Operation(summary = "Riwayat layanan transaksi", description = "Daftar transaksi_layanan pada cabang aktif; filter manual = hanya baris tanpa master layanan")
    public ResponseEntity<BaseResponse<PaginationResponse<TransaksiLayananHistoryResponse>>> getHistory(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "manual", defaultValue = "false") boolean manual) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long cabangId = tenantResolver.currentCabangId();
        PaginationResponse<TransaksiLayananHistoryResponse> data =
                transaksiLayananService.getHistoryWithPagination(page, perPage, search, manual, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil riwayat layanan", data));
    }
}
