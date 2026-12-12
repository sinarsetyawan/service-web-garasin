package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "perusahaan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Perusahaan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nama_perusahaan", nullable = false)
    private String namaPerusahaan;

    @Column(name = "alamat")
    private String alamat;

    @Column(name = "telepon")
    private String telepon;

    @Column(name = "email_owner")
    private String emailOwner;

    @Column(name = "status_platform")
    private String statusPlatform;

    @Column(name = "kode_langganan")
    private String kodeLangganan;

    @Column(name = "billing_day")
    private Integer billingDay;

    @Column(name = "platform_expired_at")
    private LocalDateTime platformExpiredAt;

    @Column(name = "platform_grace_until")
    private LocalDateTime platformGraceUntil;

    @Column(name = "trial_ended_at")
    private LocalDateTime trialEndedAt;

    @Column(name = "platform_limited_until")
    private LocalDateTime platformLimitedUntil;

    @Column(name = "platform_suspended_until")
    private LocalDateTime platformSuspendedUntil;

    @Column(name = "terminated_at")
    private LocalDateTime terminatedAt;

    @Column(name = "onboarding_completed", columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean onboardingCompleted = false;

    @Column(name = "logo", columnDefinition = "TEXT")
    private String logo;

    @Column(name = "trial_started_at")
    private LocalDateTime trialStartedAt;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

}
