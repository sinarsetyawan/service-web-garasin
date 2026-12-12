package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "promo_usage")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromoUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(name = "promo_id", nullable = false)
    private Long promoId;

    @Column(name = "pelanggan_id")
    private Long pelangganId;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "transaksi_id")
    private Long transaksiId;

    @Column(name = "penjualan_id")
    private Long penjualanId;

    @Column(name = "discount_amount", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "used_at", nullable = false)
    @Builder.Default
    private LocalDateTime usedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (usedAt == null) {
            usedAt = LocalDateTime.now();
        }
    }
}
