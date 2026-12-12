package com.bengkel.mitra_bengkel.dto.onboarding;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardingProfilRequest {
    @NotBlank(message = "Nama bengkel tidak boleh kosong")
    private String namaPerusahaan;

    @NotBlank(message = "Nomor telepon tidak boleh kosong")
    private String telepon;

    @NotBlank(message = "Alamat tidak boleh kosong")
    private String alamat;
}
