package com.bengkel.mitra_bengkel.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Baris performa seorang mekanik pada rentang tanggal: jumlah layanan yang
 * diselesaikan, total durasi pengerjaan (menit), dan total nilai jasa.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PerformaMekanikDto {
    private Long mekanikId;
    private String kodeMekanik;
    private String nama;
    private long jumlahLayanan;
    private long totalDurasiMenit;
    private BigDecimal totalNilai;
}
