package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "transaksi")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaksi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kode_transaksi", length = 50, nullable = false, unique = true)
    private String kodeTransaksi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = false)
    private Pelanggan pelanggan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kendaraan_id", nullable = false)
    private Kendaraan kendaraan;

    @Column(name = "tanggal_servis", nullable = false)
    private LocalDateTime tanggalServis;

    @Column(name = "subtotal_layanan", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal subtotalLayanan = BigDecimal.ZERO;

    @Column(name = "subtotal_barang", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal subtotalBarang = BigDecimal.ZERO;

    @Column(name = "diskon_persen", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal diskonPersen = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal diskon = BigDecimal.ZERO;

    // ── Snapshot promo yang diklaim (null = tanpa promo) ──
    @Column(name = "promo_id")
    private Long promoId;

    @Column(name = "promo_kode", length = 50)
    private String promoKode;

    @Column(name = "promo_nama", length = 150)
    private String promoNama;

    @Column(name = "nominal_promo", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nominalPromo = BigDecimal.ZERO;

    @Column(name = "fee_platform", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal feePlatform = BigDecimal.ZERO;

    @Column(name = "pajak_persen", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal pajakPersen = BigDecimal.ZERO;

    @Column(name = "nilai_pajak", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nilaiPajak = BigDecimal.ZERO;

    @Column(name = "total_biaya", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalBiaya = BigDecimal.ZERO;

    @Column(name = "metode_bayar", length = 30)
    private String metodeBayar;

    @Column(name = "nominal_diterima", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nominalDiterima = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal kembalian = BigDecimal.ZERO;

    @Column(name = "status_servis", length = 30)
    @Builder.Default
    private String statusServis = "draft";

    @Column(name = "status_pembayaran", length = 30)
    @Builder.Default
    private String statusPembayaran = "belum_lunas";

    @Column(name = "tanggal_bayar")
    private LocalDateTime tanggalBayar;

    @Column(name = "final_total_biaya", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal finalTotalBiaya = BigDecimal.ZERO;

    @Column(name = "pembulatan", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal pembulatan = BigDecimal.ZERO;

    @Column(columnDefinition = "text")
    private String keterangan;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @Column(name = "km_servis")
    private Integer kmServis;

    @Column(columnDefinition = "text")
    private String keluhan;

    @OneToMany(mappedBy = "transaksi", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TransaksiLayanan> transaksiLayananList = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "transaksi", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TransaksiBarang> transaksiBarangList = new java.util.ArrayList<>();
}
