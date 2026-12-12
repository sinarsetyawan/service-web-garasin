package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Master Kategori Kas (dinamis). Kategori inti yang dipakai engine otomatis
 * ditandai is_sistem=true agar tidak bisa dihapus/diubah user.
 */
@Entity
@Table(name = "kategori_kas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KategoriKas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 40, nullable = false)
    private String kode;

    @Column(length = 100, nullable = false)
    private String nama;

    @Column(length = 10, nullable = false)
    private String arah; // MASUK | KELUAR

    @Column(length = 10, nullable = false)
    private String sumber; // OTOMATIS | MANUAL

    @Column(name = "is_sistem", nullable = false)
    @Builder.Default
    private Boolean isSistem = false;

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
