package com.bengkel.mitra_bengkel.dto.transaksi;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiResponse {
    private Long id;
    private String kodeTransaksi;

    // Pelanggan
    private Long pelangganId;
    private String namaPelanggan;
    private String noTelepon;

    // Kendaraan
    private Long kendaraanId;
    private String nomorPolisi;
    private String merkKendaraan;
    private String tipeKendaraan;

    private LocalDateTime tanggalServis;
    private Integer kmServis;
    private String keluhan;

    // Total estimasi durasi pengerjaan seluruh layanan (dalam menit)
    private Integer estimasiPengerjaan;

    // Finances
    private BigDecimal subtotalLayanan;
    private BigDecimal subtotalBarang;
    private BigDecimal diskon;
    private BigDecimal diskonPersen;
    // Promo yang diklaim (snapshot)
    private Long promoId;
    private String promoKode;
    private String promoNama;
    private BigDecimal nominalPromo;
    private BigDecimal feePlatform;
    private BigDecimal pajakPersen;
    private BigDecimal nilaiPajak;
    private BigDecimal totalBiaya;
    private BigDecimal finalTotalBiaya;
    private BigDecimal pembulatan;
    private String metodeBayar;
    private BigDecimal nominalDiterima;
    private BigDecimal kembalian;

    // Status
    private String statusServis;
    private String statusPembayaran;
    private LocalDateTime tanggalBayar;
    private String keterangan;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<TransaksiLayananResponse> layanan;
    private List<TransaksiBarangResponse> barang;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransaksiLayananResponse {
        private Long id;
        private String type;
        private Long layananId;
        private String namaLayanan;
        private Integer durasi;
        private BigDecimal hargaLayanan;
        private Long mekanikId;
        private String namaMekanik;
        private List<Long> mekanikIds;
        private List<String> namaMekanikList;
        private String keterangan;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransaksiBarangResponse {
        private Long id;
        private Long barangId;
        private String namaBarang;
        private String kodeBarang;
        private Integer jumlah;
        private BigDecimal hargaSatuan;
        private BigDecimal subtotal;
        private String satuan;
    }
}