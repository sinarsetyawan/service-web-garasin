package com.bengkel.mitra_bengkel.dto.perusahaan;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request opsional untuk mengaktifkan kembali perusahaan (SuperAdmin).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request aktivasi kembali perusahaan")
public class ActivatePerusahaanRequest {

    @Schema(description = "Bila true, semua tagihan tertunggak ikut ditandai lunas", example = "true")
    private Boolean lunasiTagihan;
}
