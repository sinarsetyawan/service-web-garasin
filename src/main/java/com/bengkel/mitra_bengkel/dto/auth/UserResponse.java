package com.bengkel.mitra_bengkel.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String email;
    private String nama;
    private String noTelepon;
    private String alamat;
    private String role;
    private String roleNama;
    private String googleId;
    private String profilePicture;
    private Boolean emailVerified;
    private Long perusahaanId;
    private String namaPerusahaan;
    private Long cabangId;
    private String namaCabang;
    private String statusPlatform;
    private LocalDateTime platformExpiredAt;
    private LocalDateTime platformGraceUntil;
    private LocalDateTime trialEndedAt;
    private LocalDateTime platformLimitedUntil;
    private LocalDateTime platformSuspendedUntil;
    private LocalDateTime terminatedAt;
    private Boolean onboardingCompleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> permissions;
    // 2FA Google Authenticator (TOTP)
    private Boolean totpEnabled;
    private Boolean mfaVerified;
}