package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Token reset 2FA (TOTP) via email untuk SuperAdmin. Lihat PasswordResetToken. */
@Entity
@Table(name = "totp_reset_tokens", indexes = @Index(name = "idx_totp_reset_token", columnList = "token"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TotpResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_totp_reset_user"))
    private User user;

    @Column(nullable = false, unique = true, length = 255)
    private String token;

    @Column(name = "expired_at", nullable = false)
    private LocalDateTime expiredAt;

    @Column(nullable = false)
    @Builder.Default
    private Boolean used = false;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
