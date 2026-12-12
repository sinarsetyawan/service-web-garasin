package com.bengkel.mitra_bengkel.dto.pembayaran;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Input satu baris metode pembayaran (split payment). Dipakai oleh
 * PembayaranService.post(). 1..N baris per pembayaran.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Baris metode pembayaran")
public class PembayaranDetailInput {

    @NotNull(message = "Metode pembayaran wajib diisi")
    @Schema(description = "Kode metode (TUNAI/TRANSFER/QRIS)", example = "TUNAI")
    private String metode;

    @NotNull(message = "Akun kas wajib dipilih")
    @Schema(description = "ID akun kas tujuan/sumber dana", example = "1")
    private Long akunKasId;

    @NotNull(message = "Nominal wajib diisi")
    @Schema(description = "Nominal pembayaran baris ini", example = "500000")
    private BigDecimal nominal;

    @Schema(description = "Nominal diterima (khusus tunai, opsional)")
    private BigDecimal nominalDiterima;

    @Schema(description = "Kembalian (khusus tunai, opsional)")
    private BigDecimal kembalian;

    @Schema(description = "Nomor referensi transfer/QRIS (diketik manual)")
    private String referensiEksternal;
}
