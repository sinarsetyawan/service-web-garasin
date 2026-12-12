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
public class OnboardingCabangRequest {
    @NotBlank(message = "Nama cabang tidak boleh kosong")
    private String namaCabang;

    private String alamat;
    private String telepon;
}
