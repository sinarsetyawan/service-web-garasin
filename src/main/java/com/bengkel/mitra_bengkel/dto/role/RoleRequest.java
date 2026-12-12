package com.bengkel.mitra_bengkel.dto.role;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request create/update role")
public class RoleRequest {

    @Schema(description = "ID role (untuk update)", example = "1")
    private Long id;

    @NotBlank(message = "Nama role tidak boleh kosong")
    @Schema(description = "Nama role", example = "Kasir")
    private String name;

    @Schema(description = "Deskripsi role")
    private String description;

    @Schema(description = "Daftar ID permission yang di-assign ke role")
    private List<Long> permissionIds;
}
