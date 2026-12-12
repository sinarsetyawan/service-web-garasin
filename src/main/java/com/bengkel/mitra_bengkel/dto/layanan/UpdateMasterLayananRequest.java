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
@Schema(description = "DTO untuk request update master layanan (tanpa override cabang)")
public class UpdateMasterLayananRequest {

    @NotNull(message = "ID layanan tidak boleh kosong")
    private Long id;

    @NotBlank(message = "Nama layanan tidak boleh kosong")
    private String namaLayanan;

    @NotNull(message = "Durasi layanan tidak boleh kosong")
    private Integer durasi;

    @NotNull(message = "Harga layanan tidak boleh kosong")
    private BigDecimal hargaLayanan;

    private String statusLayanan;
}
