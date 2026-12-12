package com.bengkel.mitra_bengkel.dto.layanan;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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
@Schema(description = "DTO untuk request update data layanan")
public class UpdateLayananRequest {

    @NotNull(message = "ID layanan tidak boleh kosong")
    @Schema(description = "ID Layanan", example = "1")
    private Long id;

    @NotBlank(message = "Nama layanan tidak boleh kosong")
    @Schema(description = "Nama layanan", example = "Service Ringan")
    private String namaLayanan;

    @NotNull(message = "Durasi layanan tidak boleh kosong")
    @Schema(description = "Durasi proses layanan dalam menit", example = "60")
    private Integer durasi;

    @NotNull(message = "Harga layanan tidak boleh kosong")
    @Schema(description = "Harga layanan", example = "150000")
    private BigDecimal hargaLayanan;

    @Schema(description = "Status layanan (1=aktif, 0=tidak aktif)", example = "1")
    private String statusLayanan;

    @Schema(description = "Override nama di cabang aktif")
    private String namaOverride;

    @Schema(description = "Override harga di cabang aktif")
    private BigDecimal hargaLayananOverride;

    @Schema(description = "Override durasi di cabang aktif (menit)")
    private Integer durasiOverride;

    @Schema(description = "Tampilkan layanan ini di booking customer app")
    private Boolean isPublish;
}
