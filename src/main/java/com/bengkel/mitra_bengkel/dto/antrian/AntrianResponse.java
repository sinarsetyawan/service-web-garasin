package com.bengkel.mitra_bengkel.dto.antrian;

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
@Schema(description = "DTO untuk response data antrian")
public class AntrianResponse {

    @Schema(description = "ID Antrian", example = "1")
    private Long id;

    @Schema(description = "Nomor antrian", example = "001")
    private String nomorAntrian;

    @Schema(description = "Status antrian (1=aktif, 0=tidak aktif)", example = "1")
    private String statusAntrian;

    @Schema(description = "Tanggal antrian")
    private LocalDateTime tanggalAntrian;

    @Schema(description = "ID pelanggan", example = "5")
    private Long pelangganId;

    @Schema(description = "Nama pelanggan", example = "Budi Santoso")
    private String namaPelanggan;

    @Schema(description = "Nomor HP pelanggan", example = "081234567890")
    private String noHpPelanggan;

    @Schema(description = "ID cabang", example = "1")
    private Long cabangId;

    @Schema(description = "Kode cabang", example = "CBG01")
    private String kodeCabang;

    @Schema(description = "Nama cabang", example = "Cabang Utama")
    private String namaCabang;

    @Schema(description = "Alamat cabang", example = "Jl. Merdeka No. 1")
    private String alamatCabang;

    @Schema(description = "Telepon cabang", example = "021-12345678")
    private String teleponCabang;

    @Schema(description = "ID loket (diisi saat CALLING)", example = "3")
    private Long loketId;

    @Schema(description = "Nomor loket (diisi saat CALLING)", example = "3")
    private Integer nomorLoket;

    @Schema(description = "Tanggal data dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "Tanggal data terakhir diupdate")
    private LocalDateTime updatedAt;
}
