package com.bengkel.mitra_bengkel.dto.tagihan_platform;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update status tagihan platform")
public class UpdateTagihanPlatformRequest {

    @NotBlank(message = "Status tidak boleh kosong")
    @Schema(description = "Status tagihan (pending / paid / overdue)", example = "paid")
    private String status;

    @Schema(description = "Referensi pembayaran iPaymu", example = "ipaymu-ref-abc123")
    private String ipaymuReference;

    @Schema(description = "URL halaman pembayaran", example = "https://payment.ipaymu.com/...")
    private String paymentUrl;
}
