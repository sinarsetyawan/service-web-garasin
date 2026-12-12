package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kas.CreateKategoriKasRequest;
import com.bengkel.mitra_bengkel.dto.kas.KategoriKasResponse;
import com.bengkel.mitra_bengkel.dto.kas.UpdateKategoriKasRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.KategoriKasService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/kategori-kas")
@RequiredArgsConstructor
@Tag(name = "Kategori Kas API", description = "Master Kategori Kas")
public class KategoriKasController {

    private final KategoriKasService kategoriKasService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_MASTER_KATEGORI_KAS", "MENU_KAS_BANK"})
    public ResponseEntity<BaseResponse<PaginationResponse<KategoriKasResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "arah", required = false) String arah,
            @RequestParam(value = "sumber", required = false) String sumber) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil kategori kas",
                kategoriKasService.getAll(page, perPage, search, status, arah, sumber, perusahaanId)));
    }

    @GetMapping("/aktif")
    @JwtRequired(permissions = {"MENU_KAS_BANK", "MENU_MASTER_KATEGORI_KAS", "KAS_MASUK_CREATE", "KAS_KELUAR_CREATE"})
    public ResponseEntity<BaseResponse<List<KategoriKasResponse>>> getAktif(
            @RequestParam(value = "arah", required = false) String arah,
            @RequestParam(value = "sumber", required = false) String sumber) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil kategori kas aktif",
                kategoriKasService.getAktif(perusahaanId, arah, sumber)));
    }

    @PostMapping
    @JwtRequired(permissions = {"KATEGORI_KAS_CREATE"})
    public ResponseEntity<BaseResponse<KategoriKasResponse>> create(@Valid @RequestBody CreateKategoriKasRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah kategori kas", kategoriKasService.create(request, perusahaanId, cabangId)));
    }

    @PostMapping("/update-kategori-kas")
    @JwtRequired(permissions = {"KATEGORI_KAS_UPDATE"})
    public ResponseEntity<BaseResponse<KategoriKasResponse>> update(@Valid @RequestBody UpdateKategoriKasRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengubah kategori kas",
                kategoriKasService.update(request, perusahaanId)));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"KATEGORI_KAS_DELETE"})
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        kategoriKasService.delete(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus kategori kas", null));
    }
}
