package com.bengkel.mitra_bengkel.dto.userperusahaan;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update keanggotaan (membership). Field null akan diabaikan (partial update).")
public class UpdateUserPerusahaanRequest {

    @Schema(description = "ID perusahaan", example = "1")
    private Long perusahaanId;

    @Schema(description = "ID cabang (opsional)", example = "3")
    private Long cabangId;

    @Schema(description = "ID role", example = "2")
    private Long roleId;

    @Schema(description = "Status keanggotaan (0=nonaktif, 1=aktif)", example = "1")
    private String status;
}
