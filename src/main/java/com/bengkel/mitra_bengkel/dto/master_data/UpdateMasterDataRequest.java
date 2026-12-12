package com.bengkel.mitra_bengkel.dto.master_data;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update master data")
public class UpdateMasterDataRequest {

    @NotNull(message = "ID master data tidak boleh kosong")
    @Schema(description = "ID Master Data", example = "1")
    private Long id;

    @NotBlank(message = "Key tidak boleh kosong")
    @Schema(description = "Key parameter", example = "jenis_kendaraan")
    private String key;

    @NotBlank(message = "Value tidak boleh kosong")
    @Schema(description = "Value parameter", example = "Mobil")
    private String value;

    @Schema(description = "Deskripsi parameter (opsional)")
    private String description;

    @Schema(description = "Status aktif (1=aktif, 0=nonaktif)", example = "1")
    private Integer isActive;

    @Schema(description = "ID perusahaan pemilik parameter; null = global (semua perusahaan)")
    private Long perusahaanId;
}
