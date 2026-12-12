package com.bengkel.mitra_bengkel.dto.pembelian;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PembelianResponse {
    private Long id;
    private String kodePembelian;
    private Long supplierId;
    private String supplierNama;
    private LocalDateTime tanggalPembelian;
    private BigDecimal subtotal;
    private BigDecimal diskon;
    private Integer persentasePajak;
    private BigDecimal nilaiPajak;
    // private BigDecimal feePlatform;
    private BigDecimal totalPembelian;
    private Integer pembulatan;
    private BigDecimal finalTotal;
    private String statusPembelian;
    private BigDecimal totalDibayar;
    private BigDecimal sisaHutang;
    private LocalDateTime tanggalBayar;
    private LocalDateTime jatuhTempo;
    private String keterangan;
    private LocalDateTime cancelledAt;
    private Long cancelledBy;
    private String cancelReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<PembelianDetailResponse> details;
    private List<CicilanResponse> cicilan;
}
