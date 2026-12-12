package com.bengkel.mitra_bengkel.dto.retur;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LaporanReturResponse {
    private Long id;
    private String kodeRetur;
    private LocalDateTime tanggalRetur;
    private String kodeTransaksi;
    private String kodeTransaksiBarang;
    private String jenisRetur;
    private String alasanRetur;
    private String statusRetur;
    private BigDecimal totalNilaiRetur;
    private Integer totalBarangRetur;
    private String namaPelanggan;
    private String noTelepon;
    private String noPolisi;
}