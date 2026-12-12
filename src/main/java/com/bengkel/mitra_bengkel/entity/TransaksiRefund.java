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
@Table(name = "transaksi_refund")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_id", nullable = false)
    private Transaksi transaksi;

    @Column(name = "kode_refund", length = 50, unique = true)
    private String kodeRefund;

    @Column(name = "total_refund", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalRefund = BigDecimal.ZERO;

    @Column(name = "sub_total_refund", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal subTotalRefund = BigDecimal.ZERO;

    @Column(name = "total_refund_potongan", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalRefundPotongan = BigDecimal.ZERO;

    @Column(name = "persen_refund_potongan", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal persenRefundPotongan = BigDecimal.ZERO;

    @Column(name = "total_pajak_refund", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalPajakRefund = BigDecimal.ZERO;

    @Column(name = "total_diskon_refund", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalDiskonRefund = BigDecimal.ZERO;

    @Column(name = "selisih_pembulatan", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal selisihPembulatan = BigDecimal.ZERO;

    @Column(name = "total_biaya_final", precision = 15, scale = 2, columnDefinition = "DECIMAL(15,2) DEFAULT 0")
    @Builder.Default
    private BigDecimal totalBiayaFinal = BigDecimal.ZERO;

    // ── Snapshot promo proporsional (dari transaksi asal; null/0 = tanpa promo) ──
    @Column(name = "promo_id")
    private Long promoId;

    @Column(name = "promo_nama", length = 150)
    private String promoNama;

    @Column(name = "nominal_promo_refund", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nominalPromoRefund = BigDecimal.ZERO;

    @Column(name = "metode_pengembalian", length = 30)
    private String metodePengembalian;

    @Column(columnDefinition = "text")
    private String alasan;

    @Column(length = 20)
    @Builder.Default
    private String status = "draft";

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "updated_by")
    private Long updatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @OneToMany(mappedBy = "refund", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TransaksiRefundDetail> details = new java.util.ArrayList<>();
}
