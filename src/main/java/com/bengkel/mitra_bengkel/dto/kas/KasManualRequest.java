package com.bengkel.mitra_bengkel.dto.kas;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO input kas masuk/keluar manual")
public class KasManualRequest {

    @NotNull(message = "Akun kas wajib dipilih")
    @Schema(description = "ID akun kas tujuan/sumber", example = "1")
    private Long akunKasId;

    @NotNull(message = "Kategori wajib dipilih")
    @Schema(description = "ID kategori kas (sumber MANUAL)", example = "5")
    private Long kategoriKasId;

    @NotNull(message = "Nominal wajib diisi")
    @Schema(description = "Nominal", example = "1000000")
    private BigDecimal nominal;

    @Schema(description = "Metode pembayaran (TUNAI/TRANSFER/QRIS)", example = "TUNAI")
    private String metode;

    @Schema(description = "Keterangan", example = "Tambah modal awal")
    private String keterangan;

    @Schema(description = "Nomor referensi eksternal (opsional)")
    private String referensiEksternal;
}
