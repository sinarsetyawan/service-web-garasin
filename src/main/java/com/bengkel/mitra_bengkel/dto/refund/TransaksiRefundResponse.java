package com.bengkel.mitra_bengkel.dto.refund;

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
public class TransaksiRefundResponse {

    private Long id;
    private Long transaksiId;
    private String kodeTransaksi;
    private String kodeRefund;
    private BigDecimal subTotalRefund;
    private BigDecimal totalRefundPotongan;
    private BigDecimal persenRefundPotongan;
    private BigDecimal totalPajakRefund;
    private BigDecimal totalDiskonRefund;
    private BigDecimal selisihPembulatan;
    private BigDecimal totalBiayaFinal;
    private BigDecimal totalRefund;
    // Snapshot promo proporsional yang ikut dikurangkan dari pengembalian
    private Long promoId;
    private String promoNama;
    private BigDecimal nominalPromoRefund;
    private String metodePengembalian;
    private String alasan;
    private String status;
    private LocalDateTime createdAt;
    private Long createdBy;
    private Long perusahaanId;
    private Long cabangId;
    private List<TransaksiRefundDetailResponse> details;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransaksiRefundDetailResponse {
        private Long id;
        private Long transaksiBarangId;
        private Long transaksiLayananId;
        private String namaItem;
        private String tipeItem;
        private Integer qty;
        private BigDecimal harga;
        private BigDecimal subtotal;
        private BigDecimal diskon;
        private BigDecimal pajak;
    }
}
