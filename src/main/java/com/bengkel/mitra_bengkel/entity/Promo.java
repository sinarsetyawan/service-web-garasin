package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "promo")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Promo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id", nullable = false)
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @Column(name = "kode", length = 50)
    private String kode;

    @Column(name = "nama", length = 200, nullable = false)
    private String nama;

    @Column(name = "deskripsi", columnDefinition = "text")
    private String deskripsi;

    @Column(name = "promo_kind", length = 50, nullable = false)
    private String promoKind;

    @Column(name = "tanggal_mulai", nullable = false)
    private LocalDateTime tanggalMulai;

    @Column(name = "tanggal_selesai", nullable = false)
    private LocalDateTime tanggalSelesai;

    @Column(name = "kuota")
    private Integer kuota;

    @Column(name = "kuota_terpakai", nullable = false)
    @Builder.Default
    private Integer kuotaTerpakai = 0;

    @Column(name = "status", length = 1, nullable = false)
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

    @OneToMany(mappedBy = "promo", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PromoTarget> targets = new ArrayList<>();

    @OneToMany(mappedBy = "promo", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PromoRule> rules = new ArrayList<>();

    @OneToMany(mappedBy = "promo", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PromoBenefit> benefits = new ArrayList<>();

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
