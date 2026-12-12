package com.bengkel.mitra_bengkel.dto.tagihan_platform;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk response detail tagihan platform per cabang")
public class TagihanPlatformDetailResponse {

    @Schema(description = "ID detail tagihan", example = "1")
    private Long id;

    @Schema(description = "ID cabang", example = "1")
    private Long cabangId;

    @Schema(description = "Kode cabang", example = "CBG-001")
    private String kodeCabang;

    @Schema(description = "Nama cabang", example = "Cabang Utama")
    private String namaCabang;

    @Schema(description = "Status transaksi", example = "lunas")
    private String statusTransaksi;

    @Schema(description = "Jumlah transaksi pada cabang ini", example = "25")
    private Integer jumlahTransaksi;

    @Schema(description = "Total pembayaran pada cabang ini", example = "5000000.00")
    private BigDecimal totalPembayaran;

    @Schema(description = "Fee platform pada cabang ini", example = "150000.00")
    private BigDecimal feePlatform;

    @Schema(description = "Tanggal detail dibuat")
    private LocalDateTime createdAt;
}
