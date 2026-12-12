package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.PasswordResetToken;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.repository.PasswordResetTokenRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final RateLimitService rateLimitService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.password-reset.expiration-minutes:60}")
    private int expirationMinutes;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Transactional
    public void requestReset(String email) {
        rateLimitService.checkResetPasswordRate(email);
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            tokenRepository.invalidateAllByUserId(user.getId());

            String rawToken = generateSecureToken();
            PasswordResetToken token = PasswordResetToken.builder()
                    .user(user)
                    .token(rawToken)
                    .expiredAt(LocalDateTime.now().plusMinutes(expirationMinutes))
                    .used(false)
                    .createdAt(LocalDateTime.now())
                    .build();
            tokenRepository.save(token);

            String base = frontendUrl == null ? "" : frontendUrl.replaceAll("/+$", "");
            String url = base + "/reset-password?token=" + rawToken;
            emailService.sendPasswordResetEmail(user.getEmail(), user.getNama(), url);
            log.info("Token reset password dibuat untuk userId={}", user.getId());
        } else {
            log.info("Permintaan reset password untuk email tidak terdaftar: {}", email);
        }
    }

    @Transactional
    public void resetPassword(String tokenValue, String newPassword) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new BusinessException("Token tidak valid"));

        if (Boolean.TRUE.equals(token.getUsed())) {
            throw new BusinessException("Token sudah digunakan");
        }
        if (token.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Token sudah kadaluarsa");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        token.setUsed(true);
        tokenRepository.save(token);

        tokenRepository.invalidateAllByUserId(user.getId());
        log.info("Password berhasil di-reset untuk userId={}", user.getId());
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
