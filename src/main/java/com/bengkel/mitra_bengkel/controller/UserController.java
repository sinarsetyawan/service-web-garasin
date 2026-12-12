package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.user.CreateUserRequest;
import com.bengkel.mitra_bengkel.dto.user.EmailLookupResponse;
import com.bengkel.mitra_bengkel.dto.user.UpdateUserRequest;
import com.bengkel.mitra_bengkel.dto.user.UserManagementResponse;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.service.UserManagementService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.TenantResolver;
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

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User Management API", description = "API untuk mengelola data user dalam perusahaan")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);
    private final UserManagementService userManagementService;
    private final TenantResolver tenantResolver;

    // ════════════════════════════════════════════════════════════════════════════
    // ADMIN — superadmin, lintas perusahaan
    // ════════════════════════════════════════════════════════════════════════════

    @GetMapping("/admin")
    @JwtRequired(permissions = {"USER_LINTAS_PERUSAHAAN"})
    @Operation(summary = "Mengambil semua user (superadmin)",
               description = "Endpoint level superadmin untuk mengambil semua user lintas perusahaan. Filter opsional: search, status, roleId, cabangId, perusahaanId.")
    public ResponseEntity<BaseResponse<PaginationResponse<UserManagementResponse>>> getAllUsersWithAdmin(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "roleId", required = false) Long roleId,
            @RequestParam(value = "cabangId", required = false) Long cabangId,
            @RequestParam(value = "perusahaanId", required = false) Long perusahaanId) {

        log.info("Request getAllUsersWithAdmin - page: {}, perPage: {}, search: {}, status: {}, roleId: {}, cabangId: {}, perusahaanId: {}",
                page, perPage, search, status, roleId, cabangId, perusahaanId);

        PaginationResponse<UserManagementResponse> result = userManagementService.getAllUsersWithPagination(
                page, perPage, search, status, roleId, cabangId, perusahaanId, null);

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data user", result));
    }

    @PostMapping("/admin")
    @JwtRequired(permissions = {"USER_CREATE"})
    @Operation(summary = "Menambah user baru (superadmin)",
               description = "Membuat user dengan perusahaanId yang dispesifikasikan di body. Password di-hash otomatis.")
    public ResponseEntity<BaseResponse<UserManagementResponse>> createUserWithAdmin(
            @Parameter(description = "Data user baru", required = true) @Valid @RequestBody CreateUserRequest request) {

        if (request.getPerusahaanId() == null) {
            throw new BusinessException("perusahaanId wajib diisi untuk endpoint admin");
        }

        log.info("Request createUserWithAdmin - email: {}, perusahaanId: {}", request.getEmail(), request.getPerusahaanId());
        UserManagementResponse response = userManagementService.createUser(request, request.getPerusahaanId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah user baru", response));
    }

    @PostMapping("/admin/update-user/{id}")
    @JwtRequired(permissions = {"USER_UPDATE"})
    @Operation(summary = "Mengupdate user (superadmin)",
               description = "Update user tanpa scope perusahaan, dapat mengubah user lintas perusahaan.")
    public ResponseEntity<BaseResponse<UserManagementResponse>> updateUserWithAdmin(
            @Parameter(description = "ID User", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data user yang akan diupdate", required = true) @Valid @RequestBody UpdateUserRequest request) {

        log.info("Request updateUserWithAdmin - id: {}", id);
        UserManagementResponse response = userManagementService.updateUser(id, request, null);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate data user", response));
    }

    @DeleteMapping("/admin/{id}")
    @JwtRequired(permissions = {"USER_DELETE"})
    @Operation(summary = "Menonaktifkan user (superadmin)",
               description = "Menonaktifkan user (status='0') tanpa scope perusahaan. Data user tetap dipertahankan.")
    public ResponseEntity<BaseResponse<Void>> deactivateUserWithAdmin(
            @Parameter(description = "ID User", required = true) @PathVariable("id") Long id) {

        log.info("Request deactivateUserWithAdmin - id: {}", id);
        Boolean deactivated = userManagementService.deactivateUser(id, null);
        if (deactivated) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menonaktifkan user", null));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Not Found", "User tidak ditemukan"));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // CABANG — scope perusahaan dari JWT
    // ════════════════════════════════════════════════════════════════════════════

    @GetMapping("/cabang")
    @JwtRequired(permissions = {"MENU_USER_CABANG"})
    @Operation(summary = "Mengambil semua user (cabang)",
               description = "Endpoint level cabang. Scope perusahaan diambil dari JWT. Filter opsional: search, status, roleId, cabangId.")
    public ResponseEntity<BaseResponse<PaginationResponse<UserManagementResponse>>> getAllUsersWithCabang(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "roleId", required = false) Long roleId,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        String currentRole = JwtContext.getCurrentUserRole();
        Long effectiveCabangId = cabangId;
        if ("admin".equalsIgnoreCase(currentRole)) {
            effectiveCabangId = JwtContext.getCurrentCabangId();
        }

        log.info("Request getAllUsersWithCabang - page: {}, perPage: {}, search: {}, status: {}, roleId: {}, cabangId: {}, perusahaanId: {}",
                page, perPage, search, status, roleId, effectiveCabangId, perusahaanId);

        PaginationResponse<UserManagementResponse> result = userManagementService.getAllUsersWithPagination(
                page, perPage, search, status, roleId, effectiveCabangId, perusahaanId, "owner");

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data user", result));
    }

    @GetMapping("/cabang/lookup")
    @JwtRequired(permissions = {"USER_CREATE"})
    @Operation(summary = "Cek email user (cabang)",
               description = "Cek apakah email sudah terdaftar sebagai user dan apakah sudah menjadi anggota perusahaan aktif (scope dari JWT).")
    public ResponseEntity<BaseResponse<EmailLookupResponse>> lookupEmailCabang(
            @RequestParam("email") String email) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        return ResponseEntity.ok(BaseResponse.success("OK",
                userManagementService.lookupByEmail(email, perusahaanId)));
    }

    @PostMapping("/cabang")
    @JwtRequired(permissions = {"USER_CREATE"})
    @Operation(summary = "Menambah user baru (cabang)",
               description = "Membuat user dalam perusahaan yang sedang login (perusahaanId diambil dari JWT). Password di-hash otomatis.")
    public ResponseEntity<BaseResponse<UserManagementResponse>> createUserWithCabang(
            @Parameter(description = "Data user baru", required = true) @Valid @RequestBody CreateUserRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createUserWithCabang - email: {}, perusahaanId: {}", request.getEmail(), perusahaanId);
        UserManagementResponse response = userManagementService.createUser(request, perusahaanId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah user baru", response));
    }

    @PostMapping("/cabang/update-user/{id}")
    @JwtRequired(permissions = {"USER_UPDATE"})
    @Operation(summary = "Mengupdate user (cabang)",
               description = "Update user dalam scope perusahaan yang sedang login.")
    public ResponseEntity<BaseResponse<UserManagementResponse>> updateUserWithCabang(
            @Parameter(description = "ID User", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data user yang akan diupdate", required = true) @Valid @RequestBody UpdateUserRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request updateUserWithCabang - id: {}, perusahaanId: {}", id, perusahaanId);
        UserManagementResponse response = userManagementService.updateUser(id, request, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate data user", response));
    }

    @DeleteMapping("/cabang/{id}")
    @JwtRequired(permissions = {"USER_DELETE"})
    @Operation(summary = "Menonaktifkan user (cabang)",
               description = "Menonaktifkan user (status='0') dalam scope perusahaan yang sedang login. Data user tetap dipertahankan.")
    public ResponseEntity<BaseResponse<Void>> deactivateUserWithCabang(
            @Parameter(description = "ID User", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deactivateUserWithCabang - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deactivated = userManagementService.deactivateUser(id, perusahaanId);
        if (deactivated) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menonaktifkan user", null));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Not Found", "User tidak ditemukan"));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Self — update profil sendiri (tidak perlu scope perusahaan)
    // ════════════════════════════════════════════════════════════════════════════

    @PostMapping("/me")
    @JwtRequired
    @Operation(summary = "Update profil sendiri",
               description = "Update data diri user yang sedang login. Tidak perlu scope perusahaan — bisa dipakai user baru yang belum punya perusahaan.")
    public ResponseEntity<BaseResponse<UserManagementResponse>> updateSelf(
            @Parameter(description = "Data yang akan diupdate", required = true) @Valid @RequestBody UpdateUserRequest request) {

        Long currentUserId = JwtContext.getCurrentUserId();

        if (currentUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak terautentikasi"));
        }

        // Ganti password sendiri wajib memverifikasi password lama (admin reset lewat jalur lain).
        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            userManagementService.assertCurrentPassword(currentUserId, request.getCurrentPassword());
        }

        log.info("Request updateSelf - currentUserId: {}", currentUserId);
        UserManagementResponse response = userManagementService.updateUser(currentUserId, request, null);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate profil", response));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Detail (scope perusahaan dari JWT)
    // ════════════════════════════════════════════════════════════════════════════

    @GetMapping("/{id}")
    @JwtRequired
    @Operation(summary = "Mengambil detail user berdasarkan ID")
    public ResponseEntity<BaseResponse<UserManagementResponse>> getUserById(
            @Parameter(description = "ID User", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getUserById - id: {}, perusahaanId: {}", id, perusahaanId);
        UserManagementResponse response = userManagementService.getUserById(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data user", response));
    }
}
