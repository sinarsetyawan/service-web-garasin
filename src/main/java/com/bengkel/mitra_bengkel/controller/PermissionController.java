package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.role.PermissionResponse;
import com.bengkel.mitra_bengkel.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/permission")
@RequiredArgsConstructor
@Tag(name = "Permission API", description = "API untuk mengambil daftar permission RBAC")
public class PermissionController {

    private final PermissionService permissionService;

    @GetMapping
    @JwtRequired(permissions = {"MENU_ROLE"})
    @Operation(summary = "Mengambil semua permission", description = "Daftar semua permission yang tersedia untuk di-assign ke role")
    public ResponseEntity<BaseResponse<List<PermissionResponse>>> getAll() {
        List<PermissionResponse> data = permissionService.findAll();
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil daftar permission", data));
    }
}
