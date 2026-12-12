package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Schema(description = "DTO untuk mengubah promo. Target/rule/benefit di-replace penuh jika dikirim.")
public class UpdatePromoRequest extends CreatePromoRequest {

    @NotNull(message = "id tidak boleh kosong")
    @Schema(description = "ID promo yang akan diubah", example = "1")
    private Long id;
}
