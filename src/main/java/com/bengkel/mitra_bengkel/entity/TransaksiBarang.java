package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaksi_barang")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiBarang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_id", nullable = false)
    private Transaksi transaksi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barang_id", nullable = false)
    private Barang barang;

    @Column(name = "nama_barang", length = 150, nullable = false)
    private String namaBarang;

    @Column(name = "kode_barang", length = 50)
    private String kodeBarang;

    @Column(length = 30)
    private String satuan;

    @Column(nullable = false)
    private Integer jumlah;

    // @Column(name = "harga_satuan", nullable = false, precision = 15, scale = 2)
    // private BigDecimal hargaSatuan;

    @Column(precision = 15, scale = 2, insertable = false, updatable = false)
    private BigDecimal subtotal;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "harga_beli_barang_snapshot", precision = 15, scale = 2)
    private BigDecimal hargaBeliBarangSnapshot;

    @Column(name = "nama_barang_snapshot", length = 150)
    private String namaBarangSnapshot;

    @Column(name = "harga_barang_snapshot", precision = 15, scale = 2)
    private BigDecimal hargaBarangSnapshot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    // ── Data reminder servis ──
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kendaraan_id")
    private Kendaraan kendaraan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id")
    private Pelanggan pelanggan;

    @Column(name = "km_service")
    private Integer kmService;

    @Column(name = "km_reminder")
    private Integer kmReminder;

    @Column(name = "tanggal_service")
    private LocalDate tanggalService;

    @Column(name = "tanggal_reminder")
    private LocalDate tanggalReminder;

    @Column(name = "status_reminder", length = 20)
    private String statusReminder;
}
