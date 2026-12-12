package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaksi_refund_detail")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiRefundDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_id", nullable = false)
    private TransaksiRefund refund;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barang_id")
    private Barang barang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_barang_id")
    private TransaksiBarang transaksiBarang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_layanan_id")
    private TransaksiLayanan transaksiLayanan;

    @Column(name = "qty")
    @Builder.Default
    private Integer qty = 1;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal harga;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal diskon = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal pajak = BigDecimal.ZERO;

    @Column(name = "nama_item", length = 150)
    private String namaItem;

    @Column(name = "tipe_item", length = 20)
    private String tipeItem;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
