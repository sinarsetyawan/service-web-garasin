package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "stok_log")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StokLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20, nullable = false)
    private String tipe;

    @Column(name = "referensi_tipe", length = 30, nullable = false)
    private String referensiTipe;

    @Column(name = "referensi_id", nullable = false)
    private Long referensiId;

    @Column(nullable = false)
    private Integer jumlah;

    @Column(name = "stok_sebelum", nullable = false)
    private Integer stokSebelum;

    @Column(name = "stok_sesudah", nullable = false)
    private Integer stokSesudah;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", insertable = false, updatable = false)
    private User createdByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barang_id")
    private Barang barang;
}
