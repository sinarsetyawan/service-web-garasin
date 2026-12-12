package com.bengkel.mitra_bengkel.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Baris performa seorang kasir (atribusi via created_by) pada rentang tanggal:
 * transaksi servis + penjualan langsung yang sudah lunas.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PerformaKasirDto {
    private Long userId;
    private String nama;
    private long jumlahServis;
    private BigDecimal nilaiServis;
    private long jumlahPenjualan;
    private BigDecimal nilaiPenjualan;
    private long totalTransaksi;
    private BigDecimal totalNilai;
}
