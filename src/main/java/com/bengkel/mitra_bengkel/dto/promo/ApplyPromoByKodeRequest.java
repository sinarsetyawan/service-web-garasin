package com.bengkel.mitra_bengkel.dto.promo;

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
@Schema(description = "Permintaan menerapkan promo berdasarkan kode voucher")
public class ApplyPromoByKodeRequest {

    @NotBlank(message = "Kode promo tidak boleh kosong")
    @Schema(description = "Kode voucher promo", example = "LEBARAN2026")
    private String kode;
}
