package com.bengkel.mitra_bengkel.dto.kategori_barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk update kategori barang")
public class UpdateKategoriBarangRequest {

    @NotNull(message = "ID kategori tidak boleh kosong")
    @Schema(description = "ID kategori", example = "1")
    private Long id;

    @NotBlank(message = "Nama kategori tidak boleh kosong")
    @Schema(description = "Nama kategori barang", example = "Suku Cadang")
    private String nama;

    @Schema(description = "Status kategori", example = "1")
    private String status;
}
