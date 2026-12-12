package com.bengkel.mitra_bengkel.dto.layanan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LayananCabangResponse {
    private Long cabangId;
    private String namaCabang;
    private String kodeCabang;
    private String namaOverride;
    private BigDecimal hargaLayananOverride;
    private Integer durasiOverride;
    private String status;
    private Boolean isPublish;
}
