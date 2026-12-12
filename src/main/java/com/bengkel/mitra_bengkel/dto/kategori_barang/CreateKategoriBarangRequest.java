package com.bengkel.mitra_bengkel.dto.kategori_barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk membuat kategori barang baru")
public class CreateKategoriBarangRequest {

    @NotBlank(message = "Nama kategori tidak boleh kosong")
    @Schema(description = "Nama kategori barang", example = "Suku Cadang")
    private String nama;

    @Schema(description = "Status kategori", example = "1")
    private String status;
}
