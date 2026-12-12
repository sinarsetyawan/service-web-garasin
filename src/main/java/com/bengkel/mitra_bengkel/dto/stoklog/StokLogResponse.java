package com.bengkel.mitra_bengkel.dto.stoklog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk response data riwayat perubahan stok")
public class StokLogResponse {

    @Schema(description = "ID StokLog", example = "1")
    private Long id;

    @Schema(description = "Tipe perubahan stok (IN/OUT)", example = "IN")
    private String tipe;

    @Schema(description = "Tipe referensi transaksi", example = "TRANSAKSI")
    private String referensiTipe;

    @Schema(description = "ID referensi transaksi", example = "10")
    private Long referensiId;

    @Schema(description = "Jumlah perubahan stok", example = "5")
    private Integer jumlah;

    @Schema(description = "Stok sebelum perubahan", example = "20")
    private Integer stokSebelum;

    @Schema(description = "Stok sesudah perubahan", example = "25")
    private Integer stokSesudah;

    @Schema(description = "Tanggal log dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "ID user yang membuat log", example = "1")
    private Long createdBy;

    @Schema(description = "Nama user yang membuat log", example = "Budi Santoso")
    private String createdByNama;

    @Schema(description = "ID barang", example = "3")
    private Long barangId;

    @Schema(description = "Kode barang", example = "BRG-001")
    private String kodeBarang;

    @Schema(description = "Nama barang", example = "Oli Mesin 1L")
    private String namaBarang;
}
