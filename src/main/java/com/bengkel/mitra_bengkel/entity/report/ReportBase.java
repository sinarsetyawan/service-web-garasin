package com.bengkel.mitra_bengkel.entity.report;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@MappedSuperclass
@Data
public abstract class ReportBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(name = "cabang_id")
    private Long cabangId;

    // ── Tier 1: Profit & Pendapatan ──
    @Column(name = "pendapatan_servis", precision = 19, scale = 2)
    private BigDecimal pendapatanServis = BigDecimal.ZERO;

    @Column(name = "pendapatan_penjualan", precision = 19, scale = 2)
    private BigDecimal pendapatanPenjualan = BigDecimal.ZERO;

    @Column(name = "pendapatan_total", precision = 19, scale = 2)
    private BigDecimal pendapatanTotal = BigDecimal.ZERO;

    @Column(name = "hpp_barang_servis", precision = 19, scale = 2)
    private BigDecimal hppBarangServis = BigDecimal.ZERO;

    @Column(name = "hpp_barang_penjualan", precision = 19, scale = 2)
    private BigDecimal hppBarangPenjualan = BigDecimal.ZERO;

    @Column(name = "hpp_total", precision = 19, scale = 2)
    private BigDecimal hppTotal = BigDecimal.ZERO;

    @Column(name = "revenue_barang_servis", precision = 19, scale = 2)
    private BigDecimal revenueBarangServis = BigDecimal.ZERO;

    @Column(name = "revenue_barang_penjualan", precision = 19, scale = 2)
    private BigDecimal revenueBarangPenjualan = BigDecimal.ZERO;

    @Column(name = "total_laba_barang", precision = 19, scale = 2)
    private BigDecimal totalLabaBarang = BigDecimal.ZERO;

    @Column(name = "total_laba_jasa", precision = 19, scale = 2)
    private BigDecimal totalLabaJasa = BigDecimal.ZERO;

    @Column(name = "laba_kotor", precision = 19, scale = 2)
    private BigDecimal labaKotor = BigDecimal.ZERO;

    // ── Tier 1: Volume ──
    @Column(name = "jumlah_transaksi_servis")
    private Integer jumlahTransaksiServis = 0;

    @Column(name = "jumlah_transaksi_penjualan")
    private Integer jumlahTransaksiPenjualan = 0;

    @Column(name = "jumlah_pelanggan_unik")
    private Integer jumlahPelangganUnik = 0;

    // ── Tier 2: Deductions & Cashflow ──
    @Column(name = "total_diskon", precision = 19, scale = 2)
    private BigDecimal totalDiskon = BigDecimal.ZERO;

    @Column(name = "total_pajak", precision = 19, scale = 2)
    private BigDecimal totalPajak = BigDecimal.ZERO;

    @Column(name = "total_fee_platform", precision = 19, scale = 2)
    private BigDecimal totalFeePlatform = BigDecimal.ZERO;

    @Column(name = "total_refund", precision = 19, scale = 2)
    private BigDecimal totalRefund = BigDecimal.ZERO;

    @Column(name = "total_retur", precision = 19, scale = 2)
    private BigDecimal totalRetur = BigDecimal.ZERO;

    @Column(name = "total_pembelian", precision = 19, scale = 2)
    private BigDecimal totalPembelian = BigDecimal.ZERO;

    @Column(name = "pendapatan_bersih", precision = 19, scale = 2)
    private BigDecimal pendapatanBersih = BigDecimal.ZERO;

    @Column(name = "arus_kas_bersih", precision = 19, scale = 2)
    private BigDecimal arusKasBersih = BigDecimal.ZERO;

    // ── Tier 2: Operasional ──
    @Column(name = "rata_rata_nilai_transaksi", precision = 19, scale = 2)
    private BigDecimal rataRataNilaiTransaksi = BigDecimal.ZERO;

    @Column(name = "jumlah_pelanggan_baru")
    private Integer jumlahPelangganBaru = 0;

    @Column(name = "jumlah_transaksi_pembelian")
    private Integer jumlahTransaksiPembelian = 0;

    // ── Hutang supplier (snapshot saldo berjalan, bukan arus per-periode) ──
    @Column(name = "total_sisa_hutang", precision = 19, scale = 2)
    private BigDecimal totalSisaHutang = BigDecimal.ZERO;

    @Column(name = "total_hutang_jatuh_tempo", precision = 19, scale = 2)
    private BigDecimal totalHutangJatuhTempo = BigDecimal.ZERO;

    @Column(name = "jumlah_pembelian_hutang")
    private Integer jumlahPembelianHutang = 0;

    // ── Audit ──
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
