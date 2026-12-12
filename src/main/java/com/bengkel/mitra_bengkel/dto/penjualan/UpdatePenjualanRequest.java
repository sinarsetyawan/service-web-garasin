package com.bengkel.mitra_bengkel.dto.penjualan;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdatePenjualanRequest {

    @NotNull(message = "ID penjualan tidak boleh kosong")
    private Long id;

    private Long pelangganId;

    private BigDecimal diskonPersen;

    private BigDecimal diskon;

    private String metodeBayar;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;

    private BigDecimal nominalDiterima;

    private String statusPembayaran;
    
    private String keterangan;

    private java.util.List<CreatePenjualanDetailRequest> details;
}
