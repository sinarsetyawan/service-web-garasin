package com.bengkel.mitra_bengkel.dto.pembelian;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Request untuk menambah satu angsuran (cicilan) pada pembelian hutang supplier. */
@Data
public class TambahCicilanRequest {

    @NotNull(message = "Tanggal cicilan tidak boleh kosong")
    private LocalDateTime tanggalCicil;

    @NotNull(message = "Nominal cicilan tidak boleh kosong")
    @Positive(message = "Nominal cicilan harus lebih dari 0")
    private BigDecimal nominal;

    @NotNull(message = "Metode pembayaran cicilan tidak boleh kosong")
    private String metodePembayaran;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode TRANSFER/QRIS. */
    private Long akunKasId;

    private String keterangan;
}
