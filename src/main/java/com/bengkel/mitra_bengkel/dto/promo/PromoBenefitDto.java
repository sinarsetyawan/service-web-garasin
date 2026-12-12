package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Manfaat promo: PERCENTAGE_DISCOUNT / FIXED_DISCOUNT")
public class PromoBenefitDto {

    private Long id;

    @NotBlank(message = "benefit_type tidak boleh kosong")
    @Schema(description = "Jenis manfaat", example = "PERCENTAGE_DISCOUNT")
    private String benefitType;

    @Schema(description = "Nilai manfaat (persen untuk PERCENTAGE, nominal untuk FIXED)", example = "10")
    private BigDecimal benefitValue;

    @Schema(description = "Jenis target manfaat (opsional)", example = "SERVICE")
    private String targetType;

    @Schema(description = "ID target manfaat (opsional)", example = "5")
    private Long targetId;
}
