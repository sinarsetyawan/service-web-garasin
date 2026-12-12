package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "barang_stok")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Stok & harga barang per cabang")
public class BarangStok {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barang_id", nullable = false)
    private Barang barang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id", nullable = false)
    private Cabang cabang;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(name = "stok")
    private Integer stok;

    @Column(name = "stok_minimum")
    private Integer stokMinimum;

    @Column(name = "lokasi_rak")
    private String lokasiRak;

    @Column(name = "nama_override")
    private String namaOverride;

    @Column(name = "harga_jual_override", precision = 15, scale = 2)
    private BigDecimal hargaJualOverride;

    @Column(name = "harga_beli_override", precision = 15, scale = 2)
    private BigDecimal hargaBeliOverride;

    @Column(name = "status")
    private String status;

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
        if (stok == null) stok = 0;
        if (stokMinimum == null) stokMinimum = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
