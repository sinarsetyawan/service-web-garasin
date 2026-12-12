package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "nomor_transaksi", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "perusahaan_id", "cabang_id", "tipe_transaksi", "periode" })
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NomorTransaksi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(name = "cabang_id", nullable = false)
    private Long cabangId;

    @Column(name = "tipe_transaksi", nullable = false, length = 10)
    private String tipeTransaksi;

    @Column(name = "periode", nullable = false, length = 6)
    private String periode;

    @Column(name = "nomor_terakhir", nullable = false)
    @Builder.Default
    private Integer nomorTerakhir = 0;
}
