package com.bengkel.mitra_bengkel.dto.operasional;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update libur khusus")
public class UpdateOperasionalKhususRequest {

    @NotNull(message = "ID tidak boleh kosong")
    @Schema(description = "ID OperasionalKhusus", example = "1")
    private Long id;

    @NotNull(message = "Tanggal tidak boleh kosong")
    @Schema(description = "Tanggal libur khusus", example = "2026-12-25")
    private LocalDate tanggal;

    @Schema(description = "Keterangan libur", example = "Hari Natal")
    private String keterangan;
}
