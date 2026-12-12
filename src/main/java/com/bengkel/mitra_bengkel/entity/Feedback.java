package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Feedback pelanggan atas sebuah transaksi servis. Satu submit menghasilkan
 * beberapa baris (satu per aspek/kategori) yang berbagi transaksi_id & komentar.
 * Baris dibuat oleh backend mobile (Go); Java hanya membaca & mengelola
 * (ubah status / balas / hapus).
 */
@Entity
@Table(name = "feedback")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_id", nullable = false)
    private Transaksi transaksi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = false)
    private Pelanggan pelanggan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id", nullable = false)
    private Cabang cabang;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(nullable = false)
    private Short rating;

    @Column(length = 50, nullable = false)
    private String kategori;

    @Column(columnDefinition = "text")
    private String komentar;

    @Column(columnDefinition = "text")
    private String balasan;

    @Column(length = 20, nullable = false)
    @Builder.Default
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
