package com.bengkel.mitra_bengkel.dto.refund;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTransaksiRefundRequest {

    private Long id;

    private String metodePengembalian;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;

    private String alasan;

    @PositiveOrZero(message = "Total refund potongan tidak boleh negatif")
    private BigDecimal totalRefundPotongan;

    @PositiveOrZero(message = "Persen refund potongan tidak boleh negatif")
    private BigDecimal persenRefundPotongan;

    private String status;

    @NotEmpty(message = "Detail refund tidak boleh kosong")
    @Valid
    private List<CreateTransaksiRefundRequest.RefundDetailItem> details;
}
