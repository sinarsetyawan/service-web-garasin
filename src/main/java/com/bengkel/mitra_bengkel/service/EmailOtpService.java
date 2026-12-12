package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.EmailOtpCode;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.EmailOtpCodeRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Verifikasi email via kode OTP numerik 6 digit yang dikirim ke email user.
 * Kode disimpan dalam bentuk hash; berlaku 10 menit; maksimum 5 percobaan.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailOtpService {

    private final UserRepository userRepository;
    private final EmailOtpCodeRepository otpRepository;
    private final EmailService emailService;
    private final RateLimitService rateLimitService;
    private final PasswordEncoder passwordEncoder;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int EXPIRATION_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;

    /**
     * Buat kode OTP baru dan kirim ke email user. Idempoten bila email sudah terverifikasi.
     */
    @Transactional
    public void sendOtp(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            log.info("Email sudah terverifikasi untuk userId={}, lewati pengiriman OTP", userId);
            return;
        }

        rateLimitService.checkVerificationEmailRate(user.getEmail());
        otpRepository.invalidateAllByUserId(user.getId());

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        EmailOtpCode otp = EmailOtpCode.builder()
                .user(user)
                .codeHash(passwordEncoder.encode(code))
                .expiredAt(LocalDateTime.now().plusMinutes(EXPIRATION_MINUTES))
                .used(false)
                .attempts(0)
                .createdAt(LocalDateTime.now())
                .build();
        otpRepository.save(otp);

        emailService.sendEmailOtpEmail(user.getEmail(), user.getNama(), code);
        log.info("Kode OTP verifikasi email dibuat untuk userId={}", user.getId());
    }

    /**
     * Verifikasi kode OTP. Bila cocok → set emailVerified=true.
     */
    @Transactional
    public void verifyOtp(Long userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            return; // sudah terverifikasi — anggap sukses
        }

        EmailOtpCode otp = otpRepository.findTopByUserIdAndUsedFalseOrderByCreatedAtDesc(userId)
                .orElseThrow(() -> new BusinessException("Kode tidak ditemukan, silakan kirim ulang"));

        if (otp.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Kode sudah kadaluarsa, silakan kirim ulang");
        }
        if (otp.getAttempts() >= MAX_ATTEMPTS) {
            throw new BusinessException("Terlalu banyak percobaan, silakan kirim ulang kode");
        }

        if (code == null || !passwordEncoder.matches(code.trim(), otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.save(otp);
            throw new BusinessException("Kode tidak valid");
        }

        user.setEmailVerified(true);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        otp.setUsed(true);
        otpRepository.save(otp);
        otpRepository.invalidateAllByUserId(user.getId());
        log.info("Email berhasil diverifikasi via OTP untuk userId={}", user.getId());
    }
}
