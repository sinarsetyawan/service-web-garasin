package com.bengkel.mitra_bengkel.dto.auth;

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
@Schema(description = "DTO untuk verifikasi email dengan token")
public class VerifyEmailRequest {

    @NotBlank(message = "Token tidak boleh kosong")
    @Schema(description = "Token verifikasi email dari link email", example = "abc123...")
    private String token;
}
