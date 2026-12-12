package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "retur")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Retur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tanggal_retur")
    @Builder.Default
    private LocalDateTime tanggalRetur = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = true)
    private Pelanggan pelanggan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = true)
    private Supplier supplier;

    @Column(name = "no_faktur", length = 50, nullable = false)
    private String noFaktur;

    @Column(name = "tipe_retur", length = 30, nullable = false)
    private String tipeRetur;

    @Column(name = "referensi_id", nullable = false)
    private Long referensiId;

    @Column(name = "referensi_kode", nullable = false)
    private String referensiKode;

    @Column(name = "total_jumlah_retur", nullable = false)
    private Integer totalJumlahRetur;

    @Column(name = "potongan_retur", nullable = false)
    private BigDecimal potonganRetur;

    @Column(name = "persen_potongan_retur", precision = 5, scale = 2)
    private BigDecimal persenPotonganRetur;

    @Column(name = "persen_pajak_retur", precision = 5, scale = 2)
    private BigDecimal persenPajakRetur;

    @Column(name = "pajak_retur", precision = 10, scale = 2)
    private BigDecimal pajakRetur;

    @Column(name = "alasan_retur", columnDefinition = "text")
    private String alasanRetur;

    @Column(name = "status_retur", length = 20)
    @Builder.Default
    private String statusRetur = "draft";

    @Column(name = "metode_pengembalian", length = 20)
    private String metodePengembalian;

    @Column(name = "total_pengembalian", precision = 10, scale = 2)
    private BigDecimal totalPengembalian;

    // ── Snapshot promo proporsional (dari penjualan asal; null/0 = tanpa promo) ──
    @Column(name = "promo_id")
    private Long promoId;

    @Column(name = "promo_nama", length = 150)
    private String promoNama;

    @Column(name = "nominal_promo_retur", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal nominalPromoRetur = BigDecimal.ZERO;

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
        if (tanggalRetur == null)
            tanggalRetur = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
