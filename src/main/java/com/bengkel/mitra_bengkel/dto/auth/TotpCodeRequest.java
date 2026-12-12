package com.bengkel.mitra_bengkel.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Kode 6 digit dari aplikasi Google Authenticator. */
@Data
public class TotpCodeRequest {
    @NotBlank(message = "Kode wajib diisi")
    private String code;
}
