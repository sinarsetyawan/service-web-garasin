package com.bengkel.mitra_bengkel.dto.onboarding;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardingStatusResponse {
    private Boolean onboardingCompleted;
    private Boolean emailVerified;
    private Integer currentStep;
    private String namaPerusahaan;
    private String telepon;
    private String alamat;
    private String logo;
    private String namaCabang;
    private String alamatCabang;
    private String teleponCabang;
    private String statusPlatform;
    private LocalDateTime trialStartedAt;
    private LocalDateTime platformExpiredAt;
}
