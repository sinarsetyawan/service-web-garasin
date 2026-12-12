package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Keanggotaan (membership) seorang mekanik pada sebuah cabang.
 *
 * Memisahkan identitas mekanik (global per tenant via {@link Mekanik#getPerusahaan()})
 * dari penempatannya pada cabang. Satu mekanik bisa ditempatkan di banyak cabang;
 * cabang mana yang dipakai sebuah transaksi ditentukan oleh cabang aktif sesi.
 */
@Entity
@Table(name = "mekanik_cabang", uniqueConstraints = @UniqueConstraint(name = "uq_mekanik_cabang", columnNames = {
        "mekanik_id", "cabang_id" }))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MekanikCabang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mekanik_id", nullable = false)
    private Mekanik mekanik;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id", nullable = false)
    private Cabang cabang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id", nullable = false)
    private Perusahaan perusahaan;

    @Column(name = "status")
    @Builder.Default
    private String status = "1"; // 1 aktif, 0 nonaktif

    @Column(name = "joined_at")
    @Builder.Default
    private LocalDateTime joinedAt = LocalDateTime.now();

    @Column(name = "left_at")
    private LocalDateTime leftAt;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
