package com.bengkel.mitra_bengkel.dto.kategori_barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hasil impor untuk satu baris kategori barang")
public class ImportKategoriBarangRowResult {

    @Schema(description = "Nomor baris di file Excel (baris header = 1)", example = "2")
    private Integer rowNumber;

    @Schema(description = "Apakah baris ini berhasil disimpan", example = "true")
    private Boolean success;

    @Schema(description = "Nama kategori barang pada baris ini", example = "Suku Cadang")
    private String nama;

    @Schema(description = "Keterangan hasil atau alasan kegagalan", example = "Berhasil ditambahkan")
    private String message;
}
