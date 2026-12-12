package com.bengkel.mitra_bengkel.dto.layanan;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpsertLayananCabangRequest {

    @NotNull(message = "cabangId wajib diisi")
    private Long cabangId;

    private String namaOverride;
    private BigDecimal hargaLayananOverride;
    private Integer durasiOverride;
    private String status;

    private Boolean isPublish;
}
