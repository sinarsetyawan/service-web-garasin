package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.mekanik.MekanikResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.MekanikService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Mekanik dikelola sebagai user ber-role Mekanik lewat endpoint /users/cabang.
 * Controller ini hanya menyediakan daftar mekanik aktif per cabang untuk dropdown
 * transaksi service.
 */
@RestController
@RequestMapping("/api/mekanik")
@RequiredArgsConstructor
@Tag(name = "Mekanik API", description = "API daftar mekanik untuk transaksi")
public class MekanikController {

    private static final Logger log = LoggerFactory.getLogger(MekanikController.class);
    private final MekanikService mekanikService;
    private final TenantResolver tenantResolver;

    @GetMapping("/by-cabang")
    @JwtRequired(permissions = {"TRANSAKSI_CREATE"})
    @Operation(summary = "Mengambil mekanik aktif pada cabang aktif sesi", description = "Hanya mekanik yang ditempatkan & aktif di cabang aktif (atau cabang override SuperAdmin)")
    public ResponseEntity<BaseResponse<java.util.List<MekanikResponse>>> getMekanikByCabang() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            // Sesi belum memilih cabang -> kembalikan daftar kosong (filter ketat).
            return ResponseEntity.ok(BaseResponse.success(
                    "Sesi belum memilih cabang", java.util.Collections.emptyList()));
        }

        java.util.List<MekanikResponse> data = mekanikService.getAktifByCabang(perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data mekanik cabang", data));
    }
}
