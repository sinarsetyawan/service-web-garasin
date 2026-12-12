package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Ledger arus kas append-only (mirror StokLog). Satu-satunya pencatat perubahan
 * saldo akun_kas. TIDAK PERNAH di-update/hapus — koreksi lewat baris reversal
 * (reversal_of_id + status REVERSED pada baris asal).
 */
@Entity
@Table(name = "mutasi_kas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MutasiKas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "akun_kas_id", nullable = false)
    private Long akunKasId;

    @Column(nullable = false)
    private LocalDateTime tanggal;

    @Column(length = 10, nullable = false)
    private String arah; // MASUK | KELUAR

    @Column(precision = 15, scale = 2, nullable = false)
    private BigDecimal nominal;

    @Column(name = "saldo_sebelum", precision = 15, scale = 2, nullable = false)
    private BigDecimal saldoSebelum;

    @Column(name = "saldo_sesudah", precision = 15, scale = 2, nullable = false)
    private BigDecimal saldoSesudah;

    @Column(name = "kategori_kas_id")
    private Long kategoriKasId;

    @Column(name = "pembayaran_detail_id")
    private Long pembayaranDetailId;

    @Column(name = "referensi_tipe", length = 30)
    private String referensiTipe;

    @Column(name = "referensi_id")
    private Long referensiId;

    @Column(length = 255)
    private String keterangan;

    @Column(length = 10, nullable = false)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE | REVERSED

    @Column(name = "reversal_of_id")
    private Long reversalOfId;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", insertable = false, updatable = false)
    private User createdByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "akun_kas_id", insertable = false, updatable = false)
    private AkunKas akunKas;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kategori_kas_id", insertable = false, updatable = false)
    private KategoriKas kategoriKas;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;
}
