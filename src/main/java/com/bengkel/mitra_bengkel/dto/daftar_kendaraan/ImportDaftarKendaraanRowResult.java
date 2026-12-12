package com.bengkel.mitra_bengkel.dto.daftar_kendaraan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hasil impor untuk satu baris kendaraan")
public class ImportDaftarKendaraanRowResult {

    @Schema(description = "Nomor baris di file Excel (baris header = 1)", example = "2")
    private Integer rowNumber;

    @Schema(description = "Apakah baris ini berhasil disimpan", example = "true")
    private Boolean success;

    @Schema(description = "Merk kendaraan pada baris ini", example = "Toyota")
    private String merk;

    @Schema(description = "Tipe kendaraan pada baris ini", example = "Avanza")
    private String tipe;

    @Schema(description = "Keterangan hasil atau alasan kegagalan", example = "Berhasil ditambahkan")
    private String message;
}
