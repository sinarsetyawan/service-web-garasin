package com.bengkel.mitra_bengkel.dto.daftar_kendaraan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Laporan hasil impor massal daftar kendaraan")
public class ImportDaftarKendaraanResponse {

    @Schema(description = "Jumlah baris yang diproses", example = "10")
    private Integer totalRows;

    @Schema(description = "Jumlah baris yang berhasil", example = "8")
    private Integer successCount;

    @Schema(description = "Jumlah baris yang gagal", example = "2")
    private Integer failedCount;

    @Schema(description = "Rincian hasil per baris")
    private List<ImportDaftarKendaraanRowResult> results;
}
