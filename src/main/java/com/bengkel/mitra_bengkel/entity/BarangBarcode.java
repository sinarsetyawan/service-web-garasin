package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Entity
@Table(name = "barang_barcode")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Barcode pabrik yang menempel pada satu barang (banyak barcode -> 1 barang)")
public class BarangBarcode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barang_id", nullable = false)
    @Schema(description = "Barang pemilik barcode")
    private Barang barang;

    @Column(name = "barcode", nullable = false, length = 64)
    @Schema(description = "Nomor barcode pabrik (EAN/UPC)", example = "8991234567890")
    private String barcode;

    @Column(name = "is_primary")
    @Schema(description = "Barcode utama yang dipakai saat cetak label")
    private Boolean isPrimary;

    @Column(name = "perusahaan_id")
    private Long perusahaanId;

    @Column(name = "cabang_id")
    private Long cabangId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
