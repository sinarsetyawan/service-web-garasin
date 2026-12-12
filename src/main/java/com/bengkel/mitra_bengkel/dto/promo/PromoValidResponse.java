package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Promo yang valid untuk keranjang beserta estimasi diskon")
public class PromoValidResponse {

    private Long promoId;
    private String kode;
    private String nama;
    private String benefitType;
    private BigDecimal benefitValue;

    @Schema(description = "Estimasi nominal diskon", example = "30000")
    private BigDecimal discountAmount;
}
