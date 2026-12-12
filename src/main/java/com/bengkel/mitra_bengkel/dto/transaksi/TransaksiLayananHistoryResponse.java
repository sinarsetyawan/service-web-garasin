package com.bengkel.mitra_bengkel.dto.transaksi;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Baris riwayat layanan transaksi (transaksi_layanan) untuk halaman History.
 * {@code manual = true} bila baris tidak tertaut ke master layanan (layanan_id NULL).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiLayananHistoryResponse {
    private Long id;
    private Long transaksiId;
    private String kodeTransaksi;
    private LocalDateTime tanggalServis;
    private String namaLayanan;
    private boolean manual;
    private BigDecimal hargaLayanan;
    private Integer durasi;
    private String mekanikNama;
    private String statusServis;
    private String keterangan;
    private LocalDateTime createdAt;
}
