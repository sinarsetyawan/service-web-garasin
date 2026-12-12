package com.bengkel.mitra_bengkel.dto.kategori_barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Satu baris payload impor massal kategori barang.
 *
 * <p>
 * <b>Sengaja TANPA anotasi jakarta.validation.</b> Masalah pada satu baris harus
 * menjadi satu entri di laporan impor, bukan HTTP 400 untuk seluruh request.
 * Validasi per baris dilakukan di {@code KategoriBarangImportProcessor}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Satu baris data kategori barang pada impor massal")
public class ImportKategoriBarangItem {

    @Schema(description = "Nomor baris di file Excel (baris header = 1), dikembalikan apa adanya di laporan", example = "2")
    private Integer rowNumber;

    @Schema(description = "Nama kategori barang", example = "Suku Cadang")
    private String nama;

    @Schema(description = "Status kategori ('1' aktif / '0' non-aktif, opsional — default aktif)", example = "1")
    private String status;
}
