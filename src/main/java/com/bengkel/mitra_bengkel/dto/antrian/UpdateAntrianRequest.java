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
@Schema(description = "DTO untuk request update data antrian")
public class UpdateAntrianRequest {

    @NotNull(message = "ID antrian tidak boleh kosong")
    @Schema(description = "ID Antrian", example = "1")
    private Long id;

    @NotNull(message = "ID pelanggan tidak boleh kosong")
    @Schema(description = "ID pelanggan", example = "5")
    private Long pelangganId;

    @Schema(description = "Status antrian (1=aktif, 0=tidak aktif)", example = "1")
    private String statusAntrian;

    @Schema(description = "ID loket tujuan (wajib saat status CALLING)", example = "3")
    private Long loketId;
}
