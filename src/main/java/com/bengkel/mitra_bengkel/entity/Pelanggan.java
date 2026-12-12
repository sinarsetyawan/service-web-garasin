package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "pelanggan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Pelanggan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(length = 100)
    private String nama;

    @Column(length = 100)
    private String email;

    @Column(columnDefinition = "text")
    private String alamat;

    @Column(name = "no_hp", length = 20)
    private String noHp;

    @Column(name = "password")
    private String password;

    @Column(name = "password_expired_at")
    private LocalDateTime passwordExpiredAt;

    @Column(name = "tanggal_lahir")
    private LocalDate tanggalLahir;

    @Column(name = "jenis_kelamin", length = 10)
    private String jenisKelamin;

    @Column(name = "foto_profile")
    private String fotoProfile;

    @Column(name = "email_verified_at")
    private LocalDateTime emailVerifiedAt;

    @Column(name = "phone_verified_at")
    private LocalDateTime phoneVerifiedAt;

    @Column(name = "otp_code", length = 10)
    private String otpCode;

    @Column(name = "otp_expired_at")
    private LocalDateTime otpExpiredAt;

    @Column(name = "device_token", columnDefinition = "text")
    private String deviceToken;

    @Column(name = "device_type", length = 20)
    private String deviceType;

    @Column(name = "login_attempt")
    @Builder.Default
    private Integer loginAttempt = 0;

    @Column(name = "blocked_until")
    private LocalDateTime blockedUntil;

    @Column(name = "status", length = 2)
    @Builder.Default
    private String status = "1";

    @Column(name = "provider", length = 50)
    private String provider;

    @Column(name = "provider_id", length = 100)
    private String providerId;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    // Identitas pelanggan kini global (lintas perusahaan). Relasi ke tenant
    // dipindah ke entity keanggotaan PelangganPerusahaan.
    @OneToMany(mappedBy = "pelanggan", fetch = FetchType.LAZY)
    private List<PelangganPerusahaan> keanggotaan;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @OneToMany(mappedBy = "pelanggan", fetch = FetchType.LAZY)
    @OrderBy("createdAt DESC")
    private List<Transaksi> riwayatTransaksi;

    @OneToMany(mappedBy = "pelanggan", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Kendaraan> kendaraan;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
        if (updatedAt == null)
            updatedAt = now;
        if (loginAttempt == null)
            loginAttempt = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
