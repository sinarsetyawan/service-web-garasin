package com.bengkel.mitra_bengkel.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk reset password dengan token")
public class ResetPasswordRequest {

    @NotBlank(message = "Token tidak boleh kosong")
    @Schema(description = "Reset password token dari email", example = "abc123...")
    private String token;

    @NotBlank(message = "Password baru tidak boleh kosong")
    @Size(min = 6, message = "Password minimal 6 karakter")
    @Schema(description = "Password baru", example = "passwordBaru123")
    private String newPassword;
}
