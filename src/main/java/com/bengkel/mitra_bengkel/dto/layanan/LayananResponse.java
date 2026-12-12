package com.bengkel.mitra_bengkel.dto.layanan;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "DTO untuk response data layanan")
public class LayananResponse {

    private Long id;
    private String kodeLayanan;
    private String namaLayanan;
    private String namaLayananMaster;
    private String namaOverride;
    private Integer durasi;
    private Integer durasiMaster;
    private Integer durasiOverride;
    private BigDecimal hargaLayanan;
    private BigDecimal hargaLayananMaster;
    private BigDecimal hargaLayananOverride;
    private String statusLayanan;
    private String statusCabang;
    private Boolean aktifDiCabangIni;
    private Boolean isPublish;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
