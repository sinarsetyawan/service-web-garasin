package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "layanan_cabang")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Override layanan per cabang")
public class LayananCabang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "layanan_id", nullable = false)
    private Layanan layanan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id", nullable = false)
    private Cabang cabang;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(name = "nama_override")
    private String namaOverride;

    @Column(name = "harga_layanan_override", precision = 15, scale = 2)
    private BigDecimal hargaLayananOverride;

    @Column(name = "durasi_override")
    private Integer durasiOverride;

    @Column(name = "status")
    private String status;

    @Column(name = "is_publish", nullable = false)
    @Builder.Default
    private Boolean isPublish = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (status == null) status = "AKTIF";
        if (isPublish == null) isPublish = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
