package com.bengkel.mitra_bengkel.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Satu baris payload impor massal supplier.
 *
 * <p>
 * <b>Sengaja TANPA anotasi jakarta.validation.</b> Masalah pada satu baris harus
 * menjadi satu entri di laporan impor, bukan HTTP 400 untuk seluruh request.
 * Validasi per baris dilakukan di {@code SupplierImportProcessor}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Satu baris data supplier pada impor massal")
public class ImportSupplierItem {

    @Schema(description = "Nomor baris di file Excel (baris header = 1), dikembalikan apa adanya di laporan", example = "2")
    private Integer rowNumber;

    @Schema(description = "Nama supplier", example = "PT. Berkah Sentosa")
    private String namaSupplier;

    @Schema(description = "Nomor telepon (opsional)", example = "081234567890")
    private String noHp;

    @Schema(description = "Email (opsional)", example = "berkah@sentosa.com")
    private String email;

    @Schema(description = "Alamat lengkap", example = "Jl. Merdeka No 10, Jakarta Raya")
    private String alamat;

    @Schema(description = "Nama kontak person (opsional)", example = "Budi Santoso")
    private String namaKontak;
}
