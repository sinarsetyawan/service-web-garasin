package com.bengkel.mitra_bengkel.dto.layanan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * Satu baris payload impor massal layanan.
 *
 * <p>
 * <b>Sengaja TANPA anotasi jakarta.validation.</b> Masalah pada satu baris harus
 * menjadi satu entri di laporan impor, bukan HTTP 400 untuk seluruh request.
 * Validasi per baris dilakukan di {@code LayananImportProcessor}.
 *
 * <p>
 * Tidak ada field {@code kodeLayanan} — kode selalu dibuat otomatis oleh backend
 * ({@code NomorTransaksiService.generateKode}), sama seperti {@code kodeBarang}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Satu baris data layanan pada impor massal")
public class ImportLayananItem {

    @Schema(description = "Nomor baris di file Excel (baris header = 1), dikembalikan apa adanya di laporan", example = "2")
    private Integer rowNumber;

    @Schema(description = "Nama layanan", example = "Service Ringan")
    private String namaLayanan;

    @Schema(description = "Durasi proses layanan dalam menit", example = "60")
    private Integer durasi;

    @Schema(description = "Harga layanan", example = "150000")
    private BigDecimal hargaLayanan;

    @Schema(description = "Status layanan (1=aktif, 0=tidak aktif); kosong = aktif", example = "1")
    private String statusLayanan;

    @Schema(description = "Override nama di cabang aktif (opsional)")
    private String namaOverride;

    @Schema(description = "Override harga di cabang aktif (opsional)")
    private BigDecimal hargaLayananOverride;

    @Schema(description = "Override durasi di cabang aktif dalam menit (opsional)")
    private Integer durasiOverride;
}
