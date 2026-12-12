package com.bengkel.mitra_bengkel.dto.perusahaan;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerusahaanResponse {
    private Long id;

    @JsonProperty("nama_perusahaan")
    private String namaPerusahaan;

    private String alamat;
    private String telepon;
    private String logo;

    @JsonProperty("email_owner")
    private String emailOwner;

    @JsonProperty("kode_langganan")
    private String kodeLangganan;

    @JsonProperty("status_platform")
    private String statusPlatform;

    @JsonProperty("platform_expired_at")
    private LocalDateTime platformExpiredAt;

    @JsonProperty("platform_grace_until")
    private LocalDateTime platformGraceUntil;

    @JsonProperty("trial_ended_at")
    private LocalDateTime trialEndedAt;

    @JsonProperty("platform_limited_until")
    private LocalDateTime platformLimitedUntil;

    @JsonProperty("platform_suspended_until")
    private LocalDateTime platformSuspendedUntil;

    @JsonProperty("terminated_at")
    private LocalDateTime terminatedAt;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;
}
