package com.bengkel.mitra_bengkel.dto.kas;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk membuat kategori kas baru")
public class CreateKategoriKasRequest {

    @NotBlank(message = "Kode tidak boleh kosong")
    @Schema(description = "Kode unik kategori", example = "SEWA")
    private String kode;

    @NotBlank(message = "Nama tidak boleh kosong")
    @Schema(description = "Nama kategori", example = "Sewa Tempat")
    private String nama;

    @NotBlank(message = "Arah tidak boleh kosong")
    @Schema(description = "Arah: MASUK | KELUAR", example = "KELUAR")
    private String arah;

    @Schema(description = "Status aktif", example = "true")
    private Boolean isAktif;
}
