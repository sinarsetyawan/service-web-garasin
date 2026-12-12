package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Baris metode pembayaran (split payment). Σ nominal detail == pembayaran.total_tagihan.
 * Tiap baris menghasilkan satu mutasi_kas di akun_kas_id-nya.
 */
@Entity
@Table(name = "pembayaran_detail")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PembayaranDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pembayaran_id", nullable = false)
    private Pembayaran pembayaran;

    @Column(length = 30, nullable = false)
    private String metode;

    @Column(name = "akun_kas_id", nullable = false)
    private Long akunKasId;

    @Column(precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal nominal = BigDecimal.ZERO;

    @Column(name = "nominal_diterima", precision = 15, scale = 2)
    private BigDecimal nominalDiterima;

    @Column(precision = 15, scale = 2)
    private BigDecimal kembalian;

    @Column(name = "referensi_eksternal", length = 100)
    private String referensiEksternal;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
