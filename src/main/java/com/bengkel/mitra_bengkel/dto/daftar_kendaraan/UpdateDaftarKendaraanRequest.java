package com.bengkel.mitra_bengkel.dto.daftar_kendaraan;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update data daftar kendaraan")
public class UpdateDaftarKendaraanRequest {

    @NotNull(message = "ID kendaraan tidak boleh kosong")
    @Schema(description = "ID Kendaraan", example = "1")
    private Long id;

    @NotBlank(message = "Merk kendaraan tidak boleh kosong")
    @Schema(description = "Merk kendaraan", example = "Toyota")
    private String merk;

    @NotBlank(message = "Tipe kendaraan tidak boleh kosong")
    @Schema(description = "Tipe kendaraan", example = "Avanza")
    private String tipe;
}
