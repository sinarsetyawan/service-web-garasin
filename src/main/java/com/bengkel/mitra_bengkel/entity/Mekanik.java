package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Profil profesi seorang mekanik. Identitas (nama/email/telepon/alamat) diambil
 * dari {@link User} ber-role Mekanik; status/keanggotaan tenant dari
 * {@code user_perusahaan}; penempatan cabang (multi) dari {@code mekanik_cabang}.
 * Tabel ini hanya menyimpan atribut profesi + tautan ke user.
 */
@Entity
@Table(name = "mekanik")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mekanik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 30)
    private String kodeMekanik;

    @Column(length = 100)
    private String spesialisasi;

    @Column(length = 150)
    private String pengalaman;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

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

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
