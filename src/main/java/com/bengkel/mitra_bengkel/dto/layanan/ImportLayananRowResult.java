package com.bengkel.mitra_bengkel.dto.layanan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hasil impor untuk satu baris layanan")
public class ImportLayananRowResult {

    @Schema(description = "Nomor baris di file Excel (baris header = 1)", example = "2")
    private Integer rowNumber;

    @Schema(description = "Apakah baris ini berhasil disimpan", example = "true")
    private Boolean success;

    @Schema(description = "Kode layanan yang dihasilkan; null bila baris gagal", example = "SV/01001/260910/001")
    private String kodeLayanan;

    @Schema(description = "Nama layanan pada baris ini", example = "Service Ringan")
    private String namaLayanan;

    @Schema(description = "Keterangan hasil atau alasan kegagalan", example = "Berhasil ditambahkan")
    private String message;
}
