package com.bengkel.mitra_bengkel.dto.tagihan_platform;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk response data tagihan platform")
public class TagihanPlatformResponse {

    @Schema(description = "ID tagihan", example = "1")
    private Long id;

    @Schema(description = "ID perusahaan", example = "1")
    private Long perusahaanId;

    @Schema(description = "Bulan periode tagihan", example = "5")
    private Integer periodeBulan;

    @Schema(description = "Tahun periode tagihan", example = "2026")
    private Integer periodeTahun;

    @Schema(description = "Total jumlah transaksi pada periode ini", example = "120")
    private Integer totalTransaksi;

    @Schema(description = "Total fee platform yang ditagihkan", example = "360000.00")
    private BigDecimal totalFeePlatform;

    @Schema(description = "Status tagihan (pending / paid / overdue)", example = "pending")
    private String status;

    @Schema(description = "Nomor invoice", example = "INV/2026/05/0001")
    private String invoiceNumber;

    @Schema(description = "Referensi pembayaran iPaymu", example = "ipaymu-ref-abc123")
    private String ipaymuReference;

    @Schema(description = "URL halaman pembayaran", example = "https://payment.ipaymu.com/...")
    private String paymentUrl;

    @Schema(description = "Metode pembayaran aktual yang dipakai", example = "qris")
    private String paymentMethod;

    @Schema(description = "Channel pembayaran spesifik", example = "bca")
    private String paymentChannel;

    @Schema(description = "Tanggal jatuh tempo", example = "2026-05-15")
    private LocalDate jatuhTempo;

    @Schema(description = "Tanggal tagihan dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "Tanggal tagihan dilunasi")
    private LocalDateTime paidAt;

    @Schema(description = "ID user pembuat")
    private Long createdBy;

    @Schema(description = "ID user terakhir mengupdate")
    private Long updatedBy;

    @Schema(description = "Detail tagihan per cabang")
    private List<TagihanPlatformDetailResponse> details;
}
