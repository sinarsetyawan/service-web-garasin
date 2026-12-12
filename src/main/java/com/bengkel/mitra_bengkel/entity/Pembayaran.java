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

/**
 * Header Payment Engine — 1 per transaksi. Referensi polimorfik ke modul sumber
 * lewat (referensi_tipe, referensi_id). Anti catat-ganda via unique
 * (perusahaan_id, referensi_tipe, referensi_id).
 */
@Entity
@Table(name = "pembayaran")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Pembayaran {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 40, nullable = false)
    private String kode;

    @Column(name = "referensi_tipe", length = 30, nullable = false)
    private String referensiTipe;

    @Column(name = "referensi_id")
    private Long referensiId;

    @Column(length = 10, nullable = false)
    private String arah; // MASUK | KELUAR

    @Column(name = "total_tagihan", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalTagihan = BigDecimal.ZERO;

    @Column(name = "total_dibayar", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalDibayar = BigDecimal.ZERO;

    @Column(length = 10, nullable = false)
    @Builder.Default
    private String status = "DRAFT"; // DRAFT | POSTED | VOID

    @Column(name = "tanggal_bayar")
    private LocalDateTime tanggalBayar;

    @Column(length = 255)
    private String keterangan;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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

    @OneToMany(mappedBy = "pembayaran", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PembayaranDetail> details = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
