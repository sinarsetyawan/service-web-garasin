package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tagihan_platform_detail")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TagihanPlatformDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tagihan_platform_id", nullable = false)
    private TagihanPlatform tagihanPlatform;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id", nullable = false)
    private Cabang cabang;

    @Column(name = "status_transaksi", length = 20)
    private String statusTransaksi;

    @Column(name = "jumlah_transaksi")
    @Builder.Default
    private Integer jumlahTransaksi = 0;

    @Column(name = "total_pembayaran", precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalPembayaran = BigDecimal.ZERO;

    @Column(name = "fee_platform", precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal feePlatform = BigDecimal.ZERO;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
