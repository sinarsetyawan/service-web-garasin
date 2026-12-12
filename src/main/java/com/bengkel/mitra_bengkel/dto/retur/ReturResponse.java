package com.bengkel.mitra_bengkel.dto.retur;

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
public class ReturResponse {
    private Long id;
    private String noFaktur;
    private LocalDateTime tanggalRetur;

    // Pelanggan
    private Integer pelangganId;
    private String namaPelanggan;

    // Supplier
    private Long supplierId;
    private String namaSupplier;

    private String tipeRetur;        // penjualan / pembelian
    private Long referensiId;        // ID penjualan atau pembelian
    private String referensiKode;    // Kode penjualan atau pembelian
    private Integer totalJumlahRetur;
    private BigDecimal potonganRetur;
    private BigDecimal persenPotonganRetur;
    private BigDecimal persenPajakRetur;
    private BigDecimal pajakRetur;
    private String alasanRetur;
    private String statusRetur;
    private String metodePengembalian;
    private BigDecimal totalPengembalian;

    // Snapshot promo proporsional yang ikut dikurangkan dari pengembalian
    private Long promoId;
    private String promoNama;
    private BigDecimal nominalPromoRetur;

    private Long perusahaanId;
    private Long cabangId;

    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<ReturDetailResponse> details;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReturDetailResponse {
        private Long id;
        private Long barangId;
        private String namaBarangSnapshot;
        private BigDecimal hargaSatuanSnapshot;
        private BigDecimal subtotalSnapshot;
        private Integer jumlah;
        private String alasanRetur;

        // Referensi detail asal
        private Long penjualanDetailId;
        private Long pembelianDetailId;
    }
}