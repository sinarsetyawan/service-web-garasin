package com.bengkel.mitra_bengkel.dto.tagihan_platform;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request opsional untuk membuat sesi pembayaran iPaymu.
 * {@code paymentMethod} divalidasi (whitelist) di service sebelum dikirim ke iPaymu.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request pembuatan sesi pembayaran")
public class PaymentRequest {

    @Schema(description = "Metode pembayaran yang dikunci (qris / va). Kosong = semua metode.", example = "qris")
    private String paymentMethod;
}
