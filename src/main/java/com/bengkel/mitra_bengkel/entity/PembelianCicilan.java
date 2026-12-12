package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pembelian_cicilan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PembelianCicilan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pembelian_id", nullable = false)
    private Pembelian pembelian;

    @Column(name = "tanggal_cicil", nullable = false)
    private LocalDateTime tanggalCicil;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal nominal;

    @Column(name = "metode_pembayaran", length = 30)
    private String metodePembayaran;

    @Column(name = "cicilan_ke")
    private Integer cicilanKe;

    @Column(columnDefinition = "text")
    private String keterangan;

    /** Status angsuran: ACTIVE / CANCELLED. Angsuran dibatalkan tetap tersimpan sebagai riwayat. */
    @Column(length = 20, nullable = false)
    @Builder.Default
    private String status = "ACTIVE";

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancelled_by")
    private Long cancelledBy;

    @Column(name = "cancel_reason", columnDefinition = "text")
    private String cancelReason;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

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
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = "ACTIVE";
        }
    }
}
