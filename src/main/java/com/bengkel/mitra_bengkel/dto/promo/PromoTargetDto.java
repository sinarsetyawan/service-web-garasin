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
@Schema(description = "Target promo: SERVICE / PRODUCT / ALL_TRANSACTION")
public class PromoTargetDto {

    private Long id;

    @NotBlank(message = "target_type tidak boleh kosong")
    @Schema(description = "Jenis target", example = "PRODUCT")
    private String targetType;

    @Schema(description = "ID layanan/barang; null untuk ALL_TRANSACTION", example = "12")
    private Long targetId;
}
