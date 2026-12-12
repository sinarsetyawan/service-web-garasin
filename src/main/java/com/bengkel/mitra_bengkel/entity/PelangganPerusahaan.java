package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Keanggotaan (membership) seorang pelanggan pada sebuah perusahaan.
 *
 * Memisahkan identitas pelanggan global ({@link Pelanggan}: nama/email/no_hp)
 * dari relasinya ke tenant. Satu pelanggan bisa terdaftar di banyak perusahaan
 * sekaligus tanpa duplikasi identitas — meniru pola
 * {@link UserPerusahaan}.
 */
@Entity
@Table(name = "pelanggan_perusahaan", uniqueConstraints = @UniqueConstraint(name = "uq_pelanggan_perusahaan", columnNames = {
        "pelanggan_id", "perusahaan_id" }))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PelangganPerusahaan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = false)
    private Pelanggan pelanggan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id", nullable = false)
    private Perusahaan perusahaan;

    @Column(name = "status", length = 2)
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
