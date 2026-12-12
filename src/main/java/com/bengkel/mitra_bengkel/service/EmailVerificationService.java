package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.EmailVerificationToken;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.EmailVerificationTokenRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailVerificationService {

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final EmailService emailService;
    private final RateLimitService rateLimitService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.email-verification.expiration-minutes:1440}")
    private int expirationMinutes;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Buat token verifikasi baru dan kirim link verifikasi ke email user.
     * Dipakai saat registrasi (otomatis) dan saat user menekan "Kirim Ulang" di onboarding.
     */
    @Transactional
    public void requestVerification(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            log.info("Email sudah terverifikasi untuk userId={}, lewati pengiriman", userId);
            return;
        }

        rateLimitService.checkVerificationEmailRate(user.getEmail());
        tokenRepository.invalidateAllByUserId(user.getId());

        String rawToken = generateSecureToken();
        EmailVerificationToken token = EmailVerificationToken.builder()
                .user(user)
                .token(rawToken)
                .expiredAt(LocalDateTime.now().plusMinutes(expirationMinutes))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();
        tokenRepository.save(token);

        String base = frontendUrl == null ? "" : frontendUrl.replaceAll("/+$", "");
        String url = base + "/verify-email?token=" + rawToken;
        emailService.sendEmailVerificationEmail(user.getEmail(), user.getNama(), url);
        log.info("Token verifikasi email dibuat untuk userId={}", user.getId());
    }

    /**
     * Verifikasi email berdasarkan token dari link email. Set emailVerified=true.
     */
    @Transactional
    public void verifyEmail(String tokenValue) {
        EmailVerificationToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new BusinessException("Token tidak valid"));

        if (Boolean.TRUE.equals(token.getUsed())) {
            throw new BusinessException("Token sudah digunakan");
        }
        if (token.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Token sudah kadaluarsa");
        }

        User user = token.getUser();
        user.setEmailVerified(true);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        token.setUsed(true);
        tokenRepository.save(token);

        tokenRepository.invalidateAllByUserId(user.getId());
        log.info("Email berhasil diverifikasi untuk userId={}", user.getId());
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
