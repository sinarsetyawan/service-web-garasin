package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tagihan_platform")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TagihanPlatform {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id", nullable = false)
    private Perusahaan perusahaan;

    @Column(name = "periode_bulan", nullable = false)
    private Integer periodeBulan;

    @Column(name = "periode_tahun", nullable = false)
    private Integer periodeTahun;

    @Column(name = "total_transaksi")
    @Builder.Default
    private Integer totalTransaksi = 0;

    @Column(name = "total_fee_platform", precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalFeePlatform = BigDecimal.ZERO;

    @Column(length = 20)
    @Builder.Default
    private String status = "pending";

    @Column(name = "invoice_number", length = 50)
    private String invoiceNumber;

    @Column(name = "ipaymu_reference", length = 100)
    private String ipaymuReference;

    @Column(name = "payment_url", columnDefinition = "text")
    private String paymentUrl;

    /** Metode pembayaran aktual yang dipakai (mis. "qris", "va"). Diisi saat callback berhasil. */
    @Column(name = "payment_method", length = 30)
    private String paymentMethod;

    /** Channel pembayaran spesifik (mis. "bca", "mandiri"). Diisi saat callback berhasil. */
    @Column(name = "payment_channel", length = 50)
    private String paymentChannel;

    @Column(name = "jatuh_tempo")
    private LocalDate jatuhTempo;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
