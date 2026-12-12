package com.bengkel.mitra_bengkel.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hasil impor untuk satu baris supplier")
public class ImportSupplierRowResult {

    @Schema(description = "Nomor baris di file Excel (baris header = 1)", example = "2")
    private Integer rowNumber;

    @Schema(description = "Apakah baris ini berhasil disimpan", example = "true")
    private Boolean success;

    @Schema(description = "Kode supplier yang dihasilkan; null bila baris gagal", example = "01001")
    private String kodeSupplier;

    @Schema(description = "Nama supplier pada baris ini", example = "PT. Berkah Sentosa")
    private String namaSupplier;

    @Schema(description = "Keterangan hasil atau alasan kegagalan", example = "Berhasil ditambahkan")
    private String message;
}
