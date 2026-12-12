package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaksi_layanan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiLayanan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_id", nullable = false)
    private Transaksi transaksi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "layanan_id", nullable = true)
    private Layanan layanan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mekanik_id")
    private Mekanik mekanik;

    @OneToMany(mappedBy = "transaksiLayanan", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TransaksiLayananMekanik> mekanikAssignments = new ArrayList<>();

    @Column(name = "nama_layanan_snapshot", length = 150, nullable = false)
    private String namaLayananSnapshot;

    // @Column(name = "harga_layanan", nullable = false, precision = 15, scale = 2)
    // private BigDecimal hargaLayanan;

    @Column(name = "harga_layanan_snapshot", precision = 15, scale = 2)
    private BigDecimal hargaLayananSnapshot;

    @Column(name = "durasi_layanan_snapshot")
    private Integer durasiLayananSnapshot;

    @Column(columnDefinition = "text")
    private String keterangan;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;
}
