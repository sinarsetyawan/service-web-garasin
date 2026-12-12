package com.bengkel.mitra_bengkel.dto.userperusahaan;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request tambah keanggotaan (membership) user pada perusahaan")
public class CreateUserPerusahaanRequest {

    @NotNull(message = "User wajib dipilih")
    @Schema(description = "ID user yang sudah ada", example = "1")
    private Long userId;

    @Schema(description = "ID perusahaan (boleh kosong untuk membership global)", example = "1")
    private Long perusahaanId;

    @Schema(description = "ID cabang (opsional)", example = "3")
    private Long cabangId;

    @NotNull(message = "Role wajib dipilih")
    @Schema(description = "ID role", example = "2")
    private Long roleId;

    @Schema(description = "Status keanggotaan (0=nonaktif, 1=aktif)", example = "1")
    private String status;
}
