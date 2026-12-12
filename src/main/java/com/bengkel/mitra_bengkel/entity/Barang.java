package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "barang")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Entity untuk data barang")
public class Barang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "ID unik barang", example = "1")
    private Long id;

    @Column(name = "kode_barang", unique = true)
    @Schema(description = "Kode unik barang", example = "BRG001")
    private String kodeBarang;

    @Column(name = "nama_barang", nullable = false)
    @Schema(description = "Nama barang", example = "Oli Mesin")
    private String namaBarang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kategori_id")
    @Schema(description = "Kategori barang")
    private KategoriBarang kategori;

    @Column(name = "harga_beli", precision = 15, scale = 2)
    @Schema(description = "Harga beli barang", example = "50000.00")
    private BigDecimal hargaBeli;

    @Column(name = "harga_jual", precision = 15, scale = 2)
    @Schema(description = "Harga jual default (master); dapat di-override per cabang di barang_stok", example = "75000.00")
    private BigDecimal hargaJual;

    // Fase 2: stok, stokMinimum, lokasiRak pindah ke entity BarangStok (per cabang).

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "satuan_id")
    @Schema(description = "Satuan barang")
    private Satuan satuan;

    @Column(name = "deskripsi", columnDefinition = "TEXT")
    @Schema(description = "Deskripsi barang", example = "Oli mesin berkualitas tinggi")
    private String deskripsi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    @Schema(description = "Supplier barang")
    private Supplier supplier;

    @Column(name = "status")
    @Schema(description = "Status barang", example = "aktif")
    private String status;

    @Column(name = "is_reminder")
    @Schema(description = "Apakah barang ini perlu reminder servis", example = "true")
    private Boolean isReminder;

    @Column(name = "interval_km")
    @Schema(description = "Interval penggantian dalam KM", example = "5000")
    private Integer intervalKm;

    @Column(name = "interval_bulan")
    @Schema(description = "Interval penggantian dalam bulan", example = "36")
    private Integer intervalBulan;

    @Column(name = "created_at")
    @Schema(description = "Tanggal dibuat")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @Schema(description = "Tanggal diperbarui")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    @Schema(description = "Perusahaan pemilik barang")
    private Perusahaan perusahaan;

    // Fase 2: barang menjadi master per-perusahaan; relasi cabang pindah ke BarangStok.

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}