package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.userperusahaan.CreateUserPerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.userperusahaan.UpdateUserPerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.userperusahaan.UserPerusahaanResponse;
import com.bengkel.mitra_bengkel.service.UserPerusahaanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * CRUD keanggotaan (membership) {@link com.bengkel.mitra_bengkel.entity.UserPerusahaan}.
 *
 * Mengelola penugasan user yang sudah ada ke sebuah perusahaan/cabang/role serta
 * status keanggotaannya. Scope: admin/superadmin (lintas perusahaan).
 *
 * Catatan: manajemen identitas user (email/password) tetap ditangani oleh
 * {@code UserController} pada path {@code /api/users}.
 */
@RestController
@RequestMapping("/api/user-perusahaan")
@RequiredArgsConstructor
@Tag(name = "User Perusahaan API", description = "API untuk mengelola keanggotaan (membership) user pada perusahaan")
public class UserPerusahaanController {

    private static final Logger log = LoggerFactory.getLogger(UserPerusahaanController.class);
    private final UserPerusahaanService userPerusahaanService;

    @GetMapping
    @JwtRequired(permissions = {"USER_LINTAS_PERUSAHAAN"})
    @Operation(summary = "Mengambil semua keanggotaan (paginated)",
               description = "Daftar membership lintas perusahaan. Filter opsional: search (nama/email), status, roleId, cabangId, perusahaanId.")
    public ResponseEntity<BaseResponse<PaginationResponse<UserPerusahaanResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "roleId", required = false) Long roleId,
            @RequestParam(value = "cabangId", required = false) Long cabangId,
            @RequestParam(value = "perusahaanId", required = false) Long perusahaanId) {

        log.info("Request getAllUserPerusahaan - page: {}, perPage: {}, search: {}, status: {}, roleId: {}, cabangId: {}, perusahaanId: {}",
                page, perPage, search, status, roleId, cabangId, perusahaanId);

        PaginationResponse<UserPerusahaanResponse> result = userPerusahaanService.getAll(
                page, perPage, search, status, roleId, cabangId, perusahaanId);

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data keanggotaan", result));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"USER_LINTAS_PERUSAHAAN"})
    @Operation(summary = "Mengambil detail keanggotaan berdasarkan ID")
    public ResponseEntity<BaseResponse<UserPerusahaanResponse>> getById(
            @Parameter(description = "ID keanggotaan", required = true) @PathVariable("id") Long id) {

        log.info("Request getUserPerusahaanById - id: {}", id);
        UserPerusahaanResponse response = userPerusahaanService.getById(id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data keanggotaan", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"USER_CREATE"})
    @Operation(summary = "Menambah keanggotaan baru",
               description = "Menugaskan user yang sudah ada ke sebuah perusahaan/cabang/role.")
    public ResponseEntity<BaseResponse<UserPerusahaanResponse>> create(
            @Parameter(description = "Data keanggotaan baru", required = true) @Valid @RequestBody CreateUserPerusahaanRequest request) {

        log.info("Request createUserPerusahaan - userId: {}, perusahaanId: {}", request.getUserId(), request.getPerusahaanId());
        UserPerusahaanResponse response = userPerusahaanService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah keanggotaan", response));
    }

    @PostMapping("/update-user-perusahaan/{id}")
    @JwtRequired(permissions = {"USER_UPDATE"})
    @Operation(summary = "Mengupdate keanggotaan",
               description = "Update cabang/role/status keanggotaan. Field null diabaikan (partial update).")
    public ResponseEntity<BaseResponse<UserPerusahaanResponse>> update(
            @Parameter(description = "ID keanggotaan", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data keanggotaan yang akan diupdate", required = true) @Valid @RequestBody UpdateUserPerusahaanRequest request) {

        log.info("Request updateUserPerusahaan - id: {}", id);
        UserPerusahaanResponse response = userPerusahaanService.update(id, request);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate keanggotaan", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"USER_DELETE"})
    @Operation(summary = "Menghapus keanggotaan",
               description = "Menghapus baris keanggotaan secara permanen.")
    public ResponseEntity<BaseResponse<Void>> delete(
            @Parameter(description = "ID keanggotaan", required = true) @PathVariable("id") Long id) {

        log.info("Request deleteUserPerusahaan - id: {}", id);
        userPerusahaanService.delete(id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus keanggotaan", null));
    }
}
