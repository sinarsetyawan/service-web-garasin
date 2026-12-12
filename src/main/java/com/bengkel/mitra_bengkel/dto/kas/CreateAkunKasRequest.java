package com.bengkel.mitra_bengkel.dto.kas;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk membuat akun kas/bank baru")
public class CreateAkunKasRequest {

    @NotBlank(message = "Kode akun tidak boleh kosong")
    @Schema(description = "Kode unik akun", example = "BCA-01")
    private String kode;

    @NotBlank(message = "Nama akun tidak boleh kosong")
    @Schema(description = "Nama akun", example = "BCA")
    private String nama;

    @NotBlank(message = "Tipe tidak boleh kosong")
    @Schema(description = "Tipe akun: KAS | BANK", example = "BANK")
    private String tipe;

    @Schema(description = "Nomor rekening (khusus BANK)", example = "1234567890")
    private String nomorRekening;

    @Schema(description = "Atas nama rekening (khusus BANK)", example = "PT Bengkel Jaya")
    private String atasNama;

    @Schema(description = "Saldo awal", example = "0")
    private BigDecimal saldoAwal;

    @Schema(description = "Jadikan akun default per tipe", example = "false")
    private Boolean isDefault;

    @Schema(description = "Status aktif", example = "true")
    private Boolean isAktif;
}
