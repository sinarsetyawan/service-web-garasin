package com.bengkel.mitra_bengkel.dto.cabang;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCabangRequest {

    @NotBlank(message = "Nama cabang tidak boleh kosong")
    @JsonProperty("nama_cabang")
    private String namaCabang;

    private String alamat;
    private String telepon;
    private BigDecimal latitude;
    private BigDecimal longitude;

    @JsonProperty("radius_meter")
    private Integer radiusMeter;

    /** Opsional, hanya dipakai saat update. '1' = aktif, '0' = non-aktif. */
    private String status;
}
