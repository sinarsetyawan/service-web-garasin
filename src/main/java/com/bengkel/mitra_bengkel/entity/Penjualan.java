package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "penjualan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Penjualan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "no_faktur", length = 50, nullable = false, unique = true)
    private String noFaktur;

    @Column(name = "tanggal_bayar")
    private LocalDateTime tanggalBayar;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = false)
    private Pelanggan pelanggan;

    @Column(name = "subtotal_penjualan", precision = 12, scale = 2)
    private BigDecimal subtotalPenjualan;

    @Column(name = "total_penjualan", precision = 12, scale = 2)
    private BigDecimal totalPenjualan;

    @Column(name = "pembulatan", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal pembulatan = BigDecimal.ZERO;

    @Column(name = "final_total", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal finalTotal = BigDecimal.ZERO;

    @Column(name = "fee_platform", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal feePlatform = BigDecimal.ZERO;

    @Column(name = "pajak_persen", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal pajakPersen = BigDecimal.ZERO;

    @Column(name = "nilai_pajak", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nilaiPajak = BigDecimal.ZERO;

    @Column(name = "metode_bayar", length = 30)
    private String metodeBayar;

    @Column(name = "nominal_diterima", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nominalDiterima = BigDecimal.ZERO;

    @Column(name = "kembalian", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal kembalian = BigDecimal.ZERO;

    @Column(name = "status_pembayaran", length = 30)
    @Builder.Default
    private String statusPembayaran = "belum_lunas";

    @Column(name = "diskon_persen", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal diskonPersen = BigDecimal.ZERO;

    @Column(name = "diskon", precision = 15, scale = 2)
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

    @Column(columnDefinition = "text")
    private String keterangan;

    @OneToMany(mappedBy = "penjualan", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<PenjualanDetail> penjualanDetails;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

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

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
        if (updatedAt == null)
            updatedAt = now;
        if (tanggalBayar == null && "lunas".equalsIgnoreCase(statusPembayaran))
            tanggalBayar = now;
        if (feePlatform == null)
            feePlatform = BigDecimal.ZERO;
        if (pajakPersen == null)
            pajakPersen = BigDecimal.ZERO;
        if (nilaiPajak == null)
            nilaiPajak = BigDecimal.ZERO;
        if (nominalDiterima == null)
            nominalDiterima = BigDecimal.ZERO;
        if (kembalian == null)
            kembalian = BigDecimal.ZERO;
        if (statusPembayaran == null)
            statusPembayaran = "belum_lunas";
        if (diskonPersen == null)
            diskonPersen = BigDecimal.ZERO;
        if (diskon == null)
            diskon = BigDecimal.ZERO;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
