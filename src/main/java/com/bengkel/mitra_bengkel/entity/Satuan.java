package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Entity
@Table(name = "satuan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Entity untuk data satuan barang")
public class Satuan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "ID unik satuan", example = "1")
    private Long id;

    @Column(name = "kode_satuan", length = 20, nullable = false)
    @Schema(description = "Kode unik satuan", example = "LTR")
    private String kodeSatuan;

    @Column(name = "nama_satuan", length = 50, nullable = false)
    @Schema(description = "Nama satuan", example = "Liter")
    private String namaSatuan;

    @Column(name = "deskripsi", columnDefinition = "TEXT")
    @Schema(description = "Deskripsi satuan")
    private String deskripsi;

    @Column(name = "created_at", columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    @Schema(description = "Tanggal dibuat")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
