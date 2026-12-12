package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.role.RoleOptionResponse;
import com.bengkel.mitra_bengkel.dto.role.RoleOverrideRequest;
import com.bengkel.mitra_bengkel.dto.role.RoleRequest;
import com.bengkel.mitra_bengkel.dto.role.RoleResponse;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.service.RoleService;
import com.bengkel.mitra_bengkel.util.JwtContext;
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

import java.util.List;

@RestController
@RequestMapping("/api/role")
@RequiredArgsConstructor
@Tag(name = "Role API", description = "API untuk mengelola role dan permission mapping")
public class RoleController {

    private static final Logger log = LoggerFactory.getLogger(RoleController.class);
    private final RoleService roleService;

    @GetMapping
    @JwtRequired(permissions = {"MENU_ROLE"})
    @Operation(summary = "Mengambil semua role dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<RoleResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search) {

        // if (!JwtContext.hasRole("SuperAdmin")) {
        //     return ResponseEntity.status(HttpStatus.FORBIDDEN)
        //             .body(BaseResponse.error("Akses ditolak: hanya SuperAdmin yang dapat mengakses endpoint ini"));
        // }
        log.info("Request getAllRole - page: {}, perPage: {}, search: {}", page, perPage, search);
        PaginationResponse<RoleResponse> data = roleService.findAll(page, perPage, search);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data role", data));
    }

    @GetMapping("/cabang")
    @JwtRequired(permissions = {"MENU_ROLE"})
    @Operation(summary = "Mengambil role untuk user cabang (exclude SuperAdmin & Owner)")
    public ResponseEntity<BaseResponse<PaginationResponse<RoleResponse>>> getAllCabang(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search) {

        log.info("Request getAllRoleCabang - page: {}, perPage: {}, search: {}", page, perPage, search);
        PaginationResponse<RoleResponse> data = roleService.findAllCabang(page, perPage, search);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data role", data));
    }

    @GetMapping("/cabang/options")
    @JwtRequired(permissions = {"MENU_ROLE", "MENU_USER_CABANG"})
    @Operation(summary = "Daftar role ringkas untuk dropdown (tanpa permissions, exclude SuperAdmin & Owner)")
    public ResponseEntity<BaseResponse<List<RoleOptionResponse>>> getCabangOptions() {
        log.info("Request getCabangRoleOptions");
        List<RoleOptionResponse> data = roleService.findAllCabangOptions();
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil opsi role", data));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_ROLE"})
    @Operation(summary = "Mengambil detail role")
    public ResponseEntity<BaseResponse<RoleResponse>> getById(
            @Parameter(description = "ID role", required = true) @PathVariable("id") Long id) {
        RoleResponse data = roleService.findById(id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil detail role", data));
    }

    @PostMapping
    @JwtRequired(permissions = {"ROLE_CREATE"})
    @Operation(summary = "Membuat role baru")
    public ResponseEntity<BaseResponse<RoleResponse>> create(
            @Parameter(description = "Data role baru", required = true) @Valid @RequestBody RoleRequest request) {
        log.info("Request createRole payload: {}", request);
        RoleResponse data = roleService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah role baru", data));
    }

    @PostMapping("/update-role")
    @JwtRequired(permissions = {"ROLE_UPDATE"})
    @Operation(summary = "Mengupdate role")
    public ResponseEntity<BaseResponse<RoleResponse>> update(
            @Parameter(description = "Data role yang akan diupdate", required = true) @Valid @RequestBody RoleRequest request) {
        if (request.getId() == null) {
            throw new BusinessException("ID role wajib disertakan");
        }
        log.info("Request updateRole - id: {}, payload: {}", request.getId(), request);
        RoleResponse data = roleService.update(request.getId(), request);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate role", data));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"ROLE_DELETE"})
    @Operation(summary = "Menghapus role")
    public ResponseEntity<BaseResponse<Void>> delete(
            @Parameter(description = "ID role", required = true) @PathVariable("id") Long id) {
        log.info("Request deleteRole - id: {}", id);
        roleService.delete(id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus role", null));
    }

    @PostMapping("/override")
    @JwtRequired(permissions = {"MENU_ROLE"})
    @Operation(summary = "Simpan override permission role bawaan untuk tenant aktif (Owner/SuperAdmin)")
    public ResponseEntity<BaseResponse<RoleResponse>> saveOverride(
            @Valid @RequestBody RoleOverrideRequest request) {
        log.info("Request saveRoleOverride - roleId: {}", request.getRoleId());
        RoleResponse data = roleService.saveOverride(request.getRoleId(), request.getPermissionIds());
        return ResponseEntity.ok(BaseResponse.success("Berhasil menyimpan override akses role", data));
    }

    @DeleteMapping("/{id}/override")
    @JwtRequired(permissions = {"MENU_ROLE"})
    @Operation(summary = "Reset override role ke default seed untuk tenant aktif (Owner/SuperAdmin)")
    public ResponseEntity<BaseResponse<RoleResponse>> resetOverride(
            @Parameter(description = "ID role", required = true) @PathVariable("id") Long id) {
        log.info("Request resetRoleOverride - roleId: {}", id);
        RoleResponse data = roleService.resetOverride(id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengembalikan akses role ke default", data));
    }
}
