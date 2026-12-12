package com.bengkel.mitra_bengkel.dto.kas;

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
@Schema(description = "DTO untuk mengubah akun kas/bank")
public class UpdateAkunKasRequest {

    @NotNull(message = "ID wajib diisi")
    private Long id;

    private String kode;
    private String nama;
    private String tipe;
    private String nomorRekening;
    private String atasNama;
    private Boolean isDefault;
    private Boolean isAktif;
    private String status;
}
