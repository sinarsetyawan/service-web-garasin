package com.bengkel.mitra_bengkel.dto.penjualan;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreatePenjualanRequest {

    @NotNull(message = "Pelanggan ID tidak boleh kosong")
    private Long pelangganId;

    private BigDecimal diskonPersen;

    private BigDecimal diskon;

    private String metodeBayar;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;

    private BigDecimal nominalDiterima;

    private String statusPembayaran;

    private String keterangan;

    @NotNull(message = "Detail penjualan tidak boleh kosong")
    private java.util.List<CreatePenjualanDetailRequest> details;
}
