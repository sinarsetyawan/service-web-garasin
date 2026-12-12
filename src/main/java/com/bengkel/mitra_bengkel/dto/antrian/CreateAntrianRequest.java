package com.bengkel.mitra_bengkel.dto.antrian;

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
@Schema(description = "DTO untuk request tambah antrian baru")
public class CreateAntrianRequest {

    @NotNull(message = "ID pelanggan tidak boleh kosong")
    @Schema(description = "ID pelanggan", example = "5")
    private Long pelangganId;

    @Schema(description = "Status antrian (1=aktif, 0=tidak aktif)", example = "1")
    private String statusAntrian;
}
