package com.bengkel.mitra_bengkel.dto.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk membuat supplier baru")
public class CreateSupplierRequest {

    @NotBlank(message = "Nama supplier tidak boleh kosong")
    @Schema(description = "Nama supplier", example = "PT. Berkah Sentosa")
    private String namaSupplier;

    @Schema(description = "Nomor Handphone", example = "081234567890")
    private String noHp;

    @Email(message = "Format email tidak valid")
    @Schema(description = "Email supplier", example = "berkah@sentosa.com")
    private String email;

    @NotBlank(message = "Alamat tidak boleh kosong")
    @Schema(description = "Alamat lengkap supplier", example = "Jl. Merdeka No 10, Jakarta Raya")
    private String alamat;

    @Schema(description = "Nama kontak person di supplier", example = "Budi Santoso")
    private String namaKontak;
}
