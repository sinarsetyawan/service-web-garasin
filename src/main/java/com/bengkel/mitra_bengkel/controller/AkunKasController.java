package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kas.AkunKasResponse;
import com.bengkel.mitra_bengkel.dto.kas.CreateAkunKasRequest;
import com.bengkel.mitra_bengkel.dto.kas.UpdateAkunKasRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.AkunKasService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/akun-kas")
@RequiredArgsConstructor
@Tag(name = "Akun Kas API", description = "Master Kas & Bank")
public class AkunKasController {

    private final AkunKasService akunKasService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_MASTER_KAS_BANK", "MENU_KAS_BANK"})
    public ResponseEntity<BaseResponse<PaginationResponse<AkunKasResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "tipe", required = false) String tipe) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data akun kas",
                akunKasService.getAll(page, perPage, search, status, tipe, perusahaanId)));
    }

    @GetMapping("/aktif")
    @JwtRequired(permissions = {"MENU_KAS_BANK", "MENU_MASTER_KAS_BANK", "KAS_MASUK_CREATE", "KAS_KELUAR_CREATE"})
    public ResponseEntity<BaseResponse<List<AkunKasResponse>>> getAktif() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil akun kas aktif",
                akunKasService.getAktif(perusahaanId)));
    }

    @PostMapping
    @JwtRequired(permissions = {"AKUN_KAS_CREATE"})
    public ResponseEntity<BaseResponse<AkunKasResponse>> create(@Valid @RequestBody CreateAkunKasRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah akun kas", akunKasService.create(request, perusahaanId, cabangId)));
    }

    @PostMapping("/update-akun-kas")
    @JwtRequired(permissions = {"AKUN_KAS_UPDATE"})
    public ResponseEntity<BaseResponse<AkunKasResponse>> update(@Valid @RequestBody UpdateAkunKasRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengubah akun kas",
                akunKasService.update(request, perusahaanId)));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"AKUN_KAS_DELETE"})
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        akunKasService.delete(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus akun kas", null));
    }
}
