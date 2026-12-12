package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "retur_detail")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retur_id", nullable = false)
    private Retur retur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barang_id", nullable = false)
    private Barang barang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "penjualan_detail_id")
    private PenjualanDetail penjualanDetail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pembelian_detail_id")
    private PembelianDetail pembelianDetail;

    @Column(nullable = false)
    private Integer jumlah;

    @Column(name = "nama_barang_snapshot", length = 150)
    private String namaBarangSnapshot;

    @Column(name = "harga_satuan_snapshot", precision = 15, scale = 2)
    private BigDecimal hargaSatuanSnapshot;

    @Column(name = "subtotal_snapshot", precision = 15, scale = 2)
    private BigDecimal subtotalSnapshot;

    @Column(name = "alasan_retur", columnDefinition = "text")
    private String alasanRetur;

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

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
        if (updatedAt == null)
            updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
