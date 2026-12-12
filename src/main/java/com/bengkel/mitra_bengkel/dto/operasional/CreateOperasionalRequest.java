package com.bengkel.mitra_bengkel.dto.operasional;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request tambah jadwal operasional")
public class CreateOperasionalRequest {

    @NotNull(message = "Hari tidak boleh kosong")
    @Schema(description = "Hari (1=Senin...7=Minggu)", example = "1")
    private Integer hari;

    @Schema(description = "Nama hari", example = "Senin")
    private String namaHari;

    @Schema(description = "Apakah hari ini libur", example = "false")
    private Boolean isLibur;

    @Schema(description = "Jam buka (HH:mm)", example = "08:00")
    private String jamBuka;

    @Schema(description = "Jam tutup (HH:mm)", example = "17:00")
    private String jamTutup;
}
