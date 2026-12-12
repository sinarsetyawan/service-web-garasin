package com.bengkel.mitra_bengkel.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SatuanResponse {

    @Schema(description = "ID unik satuan", example = "1")
    private Long id;

    @Schema(description = "Kode unik satuan", example = "LTR")
    private String kodeSatuan;

    @Schema(description = "Nama satuan", example = "Liter")
    private String namaSatuan;

    @Schema(description = "Deskripsi satuan")
    private String deskripsi;

    @Schema(description = "Tanggal dibuat")
    private LocalDateTime createdAt;
}
