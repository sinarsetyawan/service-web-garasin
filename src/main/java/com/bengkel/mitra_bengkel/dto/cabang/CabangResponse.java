package com.bengkel.mitra_bengkel.dto.cabang;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CabangResponse {
    private Long id;

    @JsonProperty("kode_cabang")
    private String kodeCabang;

    @JsonProperty("nama_cabang")
    private String namaCabang;

    private String alamat;
    private String telepon;
    private BigDecimal latitude;
    private BigDecimal longitude;

    @JsonProperty("radius_meter")
    private Integer radiusMeter;

    @JsonProperty("perusahaan_id")
    private Long perusahaanId;

    @JsonProperty("nama_perusahaan")
    private String namaPerusahaan;

    private String status;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;
}
