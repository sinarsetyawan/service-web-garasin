package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pembelian")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Pembelian {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kode_pembelian", length = 50, nullable = false, unique = true)
    private String kodePembelian;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(name = "tanggal_pembelian", nullable = false)
    private LocalDateTime tanggalPembelian;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal diskon = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private Integer persentasePajak = 0;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal nilaiPajak = BigDecimal.ZERO;

    // @Column(name = "fee_platform", precision = 15, scale = 2)
    // @Builder.Default
    // private BigDecimal feePlatform = BigDecimal.ZERO;

    @Column(name = "total_pembelian", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalPembelian = BigDecimal.ZERO;

    @Column(name = "pembulatan", precision = 15, scale = 2)
    @Builder.Default
    private Integer pembulatan = 0;

    @Column(name = "final_total", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal finalTotal = BigDecimal.ZERO;

    @Column(name = "status_pembelian", length = 30, nullable = false)
    @Builder.Default
    private String statusPembelian = "DRAFT";

    @Column(name = "total_dibayar", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalDibayar = BigDecimal.ZERO;

    @Column(name = "sisa_hutang", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal sisaHutang = BigDecimal.ZERO;

    @Column(name = "tanggal_bayar")
    private LocalDateTime tanggalBayar;

    @Column(name = "jatuh_tempo")
    private LocalDateTime jatuhTempo;

    @Column(columnDefinition = "text")
    private String keterangan;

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

    // Audit pembatalan (soft-cancel) pembelian tempo. Diisi saat status "batal".
    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancelled_by")
    private Long cancelledBy;

    @Column(name = "cancel_reason", columnDefinition = "text")
    private String cancelReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @OneToMany(mappedBy = "pembelian", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PembelianDetail> details = new ArrayList<>();

    @OneToMany(mappedBy = "pembelian", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PembelianCicilan> cicilan = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
        if (updatedAt == null)
            updatedAt = now;
        if (tanggalPembelian == null)
            tanggalPembelian = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
