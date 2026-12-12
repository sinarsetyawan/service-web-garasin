package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.constant.MetodePembayaran;
import com.bengkel.mitra_bengkel.dto.kas.KasManualRequest;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.entity.Pembayaran;
import com.bengkel.mitra_bengkel.service.KasManualService;
import com.bengkel.mitra_bengkel.service.PembayaranService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Kas masuk/keluar manual (operasional). Berjalan lewat Payment Engine. */
@RestController
@RequestMapping("/api/kas")
@RequiredArgsConstructor
@Tag(name = "Kas Manual API", description = "Kas masuk/keluar manual")
public class KasController {

    private final KasManualService kasManualService;
    private final PembayaranService pembayaranService;
    private final TenantResolver tenantResolver;

    @PostMapping("/kas-masuk")
    @JwtRequired(permissions = {"KAS_MASUK_CREATE"})
    public ResponseEntity<BaseResponse<PembayaranResponse>> kasMasuk(@Valid @RequestBody KasManualRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        String metode = request.getMetode() != null ? request.getMetode() : MetodePembayaran.TUNAI;
        Pembayaran p = kasManualService.catatKasMasuk(request.getAkunKasId(), request.getKategoriKasId(),
                request.getNominal(), metode, request.getKeterangan(), request.getReferensiEksternal(),
                perusahaanId, cabangId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Kas masuk berhasil dicatat", pembayaranService.getById(p.getId(), perusahaanId)));
    }

    @PostMapping("/kas-keluar")
    @JwtRequired(permissions = {"KAS_KELUAR_CREATE"})
    public ResponseEntity<BaseResponse<PembayaranResponse>> kasKeluar(@Valid @RequestBody KasManualRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        String metode = request.getMetode() != null ? request.getMetode() : MetodePembayaran.TUNAI;
        Pembayaran p = kasManualService.catatKasKeluar(request.getAkunKasId(), request.getKategoriKasId(),
                request.getNominal(), metode, request.getKeterangan(), request.getReferensiEksternal(),
                perusahaanId, cabangId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Kas keluar berhasil dicatat", pembayaranService.getById(p.getId(), perusahaanId)));
    }
}
