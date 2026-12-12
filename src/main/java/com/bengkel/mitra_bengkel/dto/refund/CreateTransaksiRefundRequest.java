package com.bengkel.mitra_bengkel.dto.refund;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTransaksiRefundRequest {

    @NotNull(message = "ID transaksi tidak boleh kosong")
    private Long transaksiId;

    private String metodePengembalian;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;

    private String alasan;

    @PositiveOrZero(message = "Total refund potongan tidak boleh negatif")
    private BigDecimal totalRefundPotongan;

    @PositiveOrZero(message = "Persen refund potongan tidak boleh negatif")
    private BigDecimal persenRefundPotongan;

    @NotEmpty(message = "Detail refund tidak boleh kosong")
    @Valid
    private List<RefundDetailItem> details;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @io.swagger.v3.oas.annotations.media.Schema(name = "RefundDetailItem")
    public static class RefundDetailItem {

        /**
         * Nilai: "barang" atau "layanan"
         */
        @NotNull(message = "Tipe item tidak boleh kosong")
        private String tipeItem;

        /**
         * Diisi jika tipeItem = "barang"
         */
        private Long transaksiBarangId;

        /**
         * Diisi jika tipeItem = "layanan"
         */
        private Long transaksiLayananId;

        /**
         * Qty yang dikembalikan (hanya berlaku untuk barang)
         */
        @PositiveOrZero(message = "Qty tidak boleh negatif")
        private Integer qty;
    }
}
