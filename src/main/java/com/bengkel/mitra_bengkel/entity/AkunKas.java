package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Master Kas & Bank. Sumber/tujuan seluruh arus uang.
 * saldo_berjalan HANYA diubah oleh engine (MutasiKasService) — tidak bisa diedit manual.
 */
@Entity
@Table(name = "akun_kas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AkunKas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 30, nullable = false)
    private String kode;

    @Column(length = 100, nullable = false)
    private String nama;

    @Column(length = 10, nullable = false)
    private String tipe; // KAS | BANK

    @Column(name = "nomor_rekening", length = 50)
    private String nomorRekening;

    @Column(name = "atas_nama", length = 100)
    private String atasNama;

    @Column(name = "saldo_awal", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal saldoAwal = BigDecimal.ZERO;

    @Column(name = "saldo_berjalan", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal saldoBerjalan = BigDecimal.ZERO;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private Boolean isDefault = false;

    @Column(name = "is_aktif", nullable = false)
    @Builder.Default
    private Boolean isAktif = true;

    @Column(name = "status", nullable = false)
    @Builder.Default
    private String status = "1";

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
