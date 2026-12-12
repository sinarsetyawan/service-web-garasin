package com.bengkel.mitra_bengkel.dto.role;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk menyimpan override permission role per tenant")
public class RoleOverrideRequest {

    @NotNull(message = "roleId wajib disertakan")
    @Schema(description = "ID role bawaan yang di-override", example = "3")
    private Long roleId;

    @Schema(description = "Daftar ID permission efektif untuk role ini pada tenant aktif")
    private List<Long> permissionIds;
}
