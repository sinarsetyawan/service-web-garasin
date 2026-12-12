package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "layanan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Layanan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kode_layanan", length = 50, nullable = false, unique = true)
    private String kodeLayanan;

    @Column(name = "nama_layanan", length = 100, nullable = false)
    private String namaLayanan;

    @Column(name = "durasi", nullable = false)
    @ColumnDefault("0")
    @Builder.Default
    private Integer durasi = 0; // durasi proses layanan dalam menit

    @Column(name = "harga_layanan", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal hargaLayanan = BigDecimal.ZERO;

    @Column(name = "status_layanan", length = 20, nullable = false)
    @Builder.Default
    private String statusLayanan = "0"; // 0 non aktif, 1 aktif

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
