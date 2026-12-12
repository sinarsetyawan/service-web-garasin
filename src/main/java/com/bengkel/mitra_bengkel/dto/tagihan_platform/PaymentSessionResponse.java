package com.bengkel.mitra_bengkel.dto.tagihan_platform;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Respon pembuatan sesi pembayaran iPaymu untuk sebuah tagihan platform.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSessionResponse {
    private String paymentUrl;
    private String ipaymuReference;
}
