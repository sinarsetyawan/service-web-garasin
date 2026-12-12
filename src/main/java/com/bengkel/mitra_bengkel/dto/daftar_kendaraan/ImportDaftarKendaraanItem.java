package com.bengkel.mitra_bengkel.dto.daftar_kendaraan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Satu baris payload impor massal daftar kendaraan.
 *
 * <p>
 * <b>Sengaja TANPA anotasi jakarta.validation.</b> Masalah pada satu baris harus
 * menjadi satu entri di laporan impor, bukan HTTP 400 untuk seluruh request.
 * Validasi per baris dilakukan di {@code DaftarKendaraanImportProcessor}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Satu baris data kendaraan pada impor massal")
public class ImportDaftarKendaraanItem {

    @Schema(description = "Nomor baris di file Excel (baris header = 1), dikembalikan apa adanya di laporan", example = "2")
    private Integer rowNumber;

    @Schema(description = "Merk kendaraan", example = "Toyota")
    private String merk;

    @Schema(description = "Tipe kendaraan", example = "Avanza")
    private String tipe;
}
