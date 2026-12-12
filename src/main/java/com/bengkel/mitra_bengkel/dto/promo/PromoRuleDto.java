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
@Schema(description = "Syarat promo: MIN_AMOUNT / MIN_QTY")
public class PromoRuleDto {

    private Long id;

    @NotBlank(message = "rule_type tidak boleh kosong")
    @Schema(description = "Jenis syarat", example = "MIN_AMOUNT")
    private String ruleType;

    @Schema(description = "Operator perbandingan", example = ">=")
    private String operator;

    @Schema(description = "Nilai syarat", example = "300000")
    private String ruleValue;
}
