package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Keanggotaan (membership) seorang user pada sebuah perusahaan.
 *
 * Memisahkan identitas ({@link User}: email/password) dari keanggotaan tenant.
 * Satu user bisa punya banyak membership aktif sekaligus (multi-aktif); tenant
 * yang dipakai pada sebuah sesi ditentukan saat login / switch tenant.
 */
@Entity
@Table(name = "user_perusahaan", uniqueConstraints = @UniqueConstraint(name = "uq_user_perusahaan", columnNames = {
        "user_id", "perusahaan_id" }))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPerusahaan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Boleh null untuk membership global (mis. SuperAdmin pemilik aplikasi) yang
    // tidak terikat ke perusahaan manapun.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private Role role;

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

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
