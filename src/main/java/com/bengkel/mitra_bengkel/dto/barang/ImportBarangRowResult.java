package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hasil impor untuk satu baris")
public class ImportBarangRowResult {

    @Schema(description = "Nomor baris di file Excel (baris header = 1)", example = "2")
    private Integer rowNumber;

    @Schema(description = "Apakah baris ini berhasil disimpan", example = "true")
    private Boolean success;

    @Schema(description = "Kode barang yang dihasilkan; null bila baris gagal", example = "BR/01001/260910/001")
    private String kodeBarang;

    @Schema(description = "Nama barang pada baris ini", example = "Oli Mesin 10W-40")
    private String namaBarang;

    @Schema(description = "Keterangan hasil atau alasan kegagalan", example = "Berhasil ditambahkan")
    private String message;
}
