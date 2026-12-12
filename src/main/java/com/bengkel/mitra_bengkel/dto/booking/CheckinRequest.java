package com.bengkel.mitra_bengkel.dto.booking;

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
@Schema(description = "DTO untuk request check-in booking (koordinat GPS pelanggan, opsional)")
public class CheckinRequest {

    @Schema(description = "Latitude lokasi pelanggan saat check-in")
    private BigDecimal latitude;

    @Schema(description = "Longitude lokasi pelanggan saat check-in")
    private BigDecimal longitude;
}
