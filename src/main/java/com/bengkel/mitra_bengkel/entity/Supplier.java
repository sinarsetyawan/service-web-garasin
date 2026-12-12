package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "supplier")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Kode unik per perusahaan: 2 digit nomor urut cabang + 3 digit sequence.
     * Dibuat sekali saat supplier didaftarkan dan tidak pernah berubah.
     */
    @Column(name = "kode_supplier", length = 20)
    private String kodeSupplier;

    /** Sequence supplier dalam satu cabang, dipakai untuk membentuk kodeSupplier. */
    @Column(name = "nomor_urut")
    private Integer nomorUrut;

    /**
     * Cabang tempat supplier didaftarkan — hanya penanda asal kode, BUKAN pembatasan
     * akses. Supplier tetap milik perusahaan dan bisa dipakai semua cabang.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @Column(name = "nama_supplier", length = 150, nullable = false)
    private String namaSupplier;

    @Column(name = "no_hp", length = 30)
    private String noHp;

    @Column(length = 150)
    private String email;

    @Column(columnDefinition = "text")
    private String alamat;

    @Column(name = "nama_kontak", length = 150)
    private String namaKontak;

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
