package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.cabang.CabangResponse;
import com.bengkel.mitra_bengkel.dto.cabang.CreateCabangRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.CabangService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/cabang")
@RequiredArgsConstructor
@Tag(name = "Cabang API", description = "API untuk mengelola data cabang bengkel")
public class CabangController {

    private final CabangService cabangService;
    private static final Logger log = LoggerFactory.getLogger(CabangController.class);

    @GetMapping
    @JwtRequired(permissions = {"MENU_CABANG"})
    @Operation(summary = "Mengambil semua cabang", description = "Endpoint untuk mengambil data cabang dengan pagination. Filter status opsional: '1' = aktif, '0' = non-aktif, kosong = semua.")
    public ResponseEntity<BaseResponse<PaginationResponse<CabangResponse>>> getAllCabang(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request getAllCabang - userId: {}, status: {}", currentUserId, status);

        PaginationResponse<CabangResponse> result = cabangService.getAllCabang(page, limit, search, status,
                currentUserId);

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data cabang", result));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_CABANG"})
    @Operation(summary = "Mengambil cabang berdasarkan ID", description = "Endpoint untuk mengambil data cabang berdasarkan ID")
    public ResponseEntity<BaseResponse<CabangResponse>> getCabangById(@Parameter(description = "ID Cabang", required = true) @PathVariable("id") Long id) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request getCabangById - id: {}, userId: {}", id, currentUserId);

        CabangResponse response = cabangService.getCabangByIdAsync(id, currentUserId);
        if (response != null) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data cabang", response));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Cabang tidak ditemukan", "Data tidak ditemukan"));
        }
    }

    @PostMapping
    @JwtRequired(permissions = {"CABANG_CREATE"})
    @Operation(summary = "Menambah cabang baru", description = "Endpoint untuk menambah cabang baru ke database")
    public ResponseEntity<BaseResponse<CabangResponse>> createCabang(
            @Parameter(description = "Data cabang baru", required = true) @Valid @RequestBody CreateCabangRequest request) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request createCabang - namaCabang: {}, userId: {}", request.getNamaCabang(), currentUserId);

        CabangResponse response = cabangService.createCabangAsync(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah cabang baru", response));
    }

    @PutMapping("/{id}")
    @JwtRequired(permissions = {"CABANG_UPDATE"})
    @Operation(summary = "Mengupdate cabang", description = "Endpoint untuk mengupdate data cabang berdasarkan ID")
    public ResponseEntity<BaseResponse<CabangResponse>> updateCabang(@Parameter(description = "ID Cabang", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data cabang yang akan diupdate", required = true) @Valid @RequestBody CreateCabangRequest request) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request updateCabang - id: {}, userId: {}", id, currentUserId);

        CabangResponse response = cabangService.updateCabangAsync(id, request, currentUserId);
        if (response != null) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate cabang", response));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Cabang tidak ditemukan", "Data tidak ditemukan"));
        }
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"CABANG_DELETE"})
    @Operation(summary = "Menghapus cabang", description = "Endpoint untuk menghapus cabang berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteCabang(
            @Parameter(description = "ID cabang", required = true) @PathVariable("id") Long id) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request deleteCabang - id: {}, userId: {}", id, currentUserId);

        Boolean deleted = cabangService.deleteCabangAsync(id, currentUserId);
        if (deleted != null && deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus cabang", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Cabang tidak ditemukan", "Data tidak ditemukan"));
        }
    }

    @GetMapping("/admin")
    @JwtRequired(permissions = {"MENU_CABANG"})
    @Operation(summary = "Mengambil cabang by perusahaan (superadmin)",
               description = "Endpoint level superadmin untuk mengambil semua cabang aktif milik satu perusahaan tanpa scope tenant JWT.")
    public ResponseEntity<BaseResponse<List<CabangResponse>>> getCabangAdminByPerusahaan(
            @RequestParam Long perusahaanId) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request getCabangAdmin - perusahaanId: {}, userId: {}", perusahaanId, currentUserId);
        List<CabangResponse> result = cabangService.getCabangByPerusahaanId(perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data cabang", result));
    }

    @GetMapping("/search")
    @JwtRequired(permissions = {"MENU_CABANG"})
    @Operation(summary = "Mencari cabang berdasarkan nama atau kode", description = "Endpoint untuk mencari cabang berdasarkan keyword")
    public ResponseEntity<BaseResponse<List<CabangResponse>>> searchCabang(
            @Parameter(description = "Kata kunci pencarian", required = true) @RequestParam String keyword) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request searchCabang - keyword: {}, userId: {}", keyword, currentUserId);

        List<CabangResponse> resultList = cabangService.searchCabangAsync(keyword, currentUserId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mencari data cabang", resultList));
    }
}
