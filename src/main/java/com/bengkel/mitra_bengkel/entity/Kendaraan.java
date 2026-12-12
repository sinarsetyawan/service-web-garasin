package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "kendaraan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Kendaraan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = false)
    private Pelanggan pelanggan;

    @Column(name = "nomor_polisi", length = 20, nullable = false)
    private String nomorPolisi;

    @Column(length = 50, nullable = false)
    private String merk;

    @Column(length = 50)
    private String tipe;

    @Column(name = "tahun")
    private Integer tahun;

    @Column(length = 30)
    private String warna;

    @Column(name = "nomor_rangka", length = 100)
    private String nomorRangka;

    @Column(name = "nomor_mesin", length = 100)
    private String nomorMesin;

    @Column(name = "counter_servis")
    @Builder.Default
    private Integer counterServis = 0;

    @Column(name = "status", length = 1)
    @Builder.Default
    private String status = "0";

    @Column(name = "kilometer_terakhir")
    @Builder.Default
    private Integer kilometerTerakhir = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "daftar_kendaraan_id")
    private DaftarKendaraan daftarKendaraan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
