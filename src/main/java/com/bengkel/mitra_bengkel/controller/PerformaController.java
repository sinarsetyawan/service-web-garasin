package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.response.PerformaGudangDto;
import com.bengkel.mitra_bengkel.dto.response.PerformaKasirDto;
import com.bengkel.mitra_bengkel.dto.response.PerformaMekanikDto;
import com.bengkel.mitra_bengkel.service.report.PerformaService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/performa")
@RequiredArgsConstructor
@Tag(name = "Performa API", description = "Laporan performa per role (mekanik / kasir / gudang)")
public class PerformaController {

    private final PerformaService performaService;
    private final TenantResolver tenantResolver;

    /** cabangId 0/null = gabungan seluruh cabang; selain itu pakai cabang diminta atau cabang sesi. */
    private Long resolveCabang(Long cabangId) {
        if (cabangId != null && cabangId == 0L) return null;
        return cabangId != null ? cabangId : tenantResolver.currentCabangId();
    }

    @GetMapping("/mekanik")
    @JwtRequired(permissions = {"MENU_PERFORMA"})
    @Operation(summary = "Performa mekanik", description = "Total durasi & jumlah layanan selesai per mekanik pada rentang tanggal")
    public ResponseEntity<BaseResponse<List<PerformaMekanikDto>>> mekanik(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        List<PerformaMekanikDto> data = performaService.mekanikPerforma(perusahaanId, resolveCabang(cabangId), start, end);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil performa mekanik", data));
    }

    @GetMapping("/kasir")
    @JwtRequired(permissions = {"MENU_PERFORMA"})
    @Operation(summary = "Performa kasir", description = "Jumlah & nilai transaksi servis + penjualan lunas per kasir (created_by)")
    public ResponseEntity<BaseResponse<List<PerformaKasirDto>>> kasir(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        List<PerformaKasirDto> data = performaService.kasirPerforma(perusahaanId, resolveCabang(cabangId), start, end);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil performa kasir", data));
    }

    @GetMapping("/gudang")
    @JwtRequired(permissions = {"MENU_PERFORMA"})
    @Operation(summary = "Performa gudang", description = "Total barang masuk, keluar, dan penyesuaian stok per staf gudang (created_by)")
    public ResponseEntity<BaseResponse<List<PerformaGudangDto>>> gudang(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        List<PerformaGudangDto> data = performaService.gudangPerforma(perusahaanId, resolveCabang(cabangId), start, end);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil performa gudang", data));
    }
}
