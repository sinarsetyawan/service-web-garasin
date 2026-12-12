package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.auth.TotpSetupResponse;
import com.bengkel.mitra_bengkel.entity.TotpResetToken;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.TotpResetTokenRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.util.Utils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

/**
 * Enrollment & verifikasi 2FA berbasis TOTP (RFC 6238) yang kompatibel dengan
 * Google Authenticator. Secret disimpan per-user di tabel users.
 */
@Service
@Slf4j
public class TotpService {

    private static final String ISSUER = "Garasin";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final TotpResetTokenRepository resetTokenRepository;
    private final EmailService emailService;
    private final SecretGenerator secretGenerator = new DefaultSecretGenerator();
    private final QrGenerator qrGenerator = new ZxingPngQrGenerator();
    private final CodeVerifier codeVerifier =
            new DefaultCodeVerifier(new DefaultCodeGenerator(), new SystemTimeProvider());

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.password-reset.expiration-minutes:60}")
    private int resetExpirationMinutes;

    public TotpService(UserRepository userRepository,
            TotpResetTokenRepository resetTokenRepository,
            EmailService emailService) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.emailService = emailService;
    }

    /**
     * Generate secret baru + QR. Secret disimpan sebagai pending (totp_enabled
     * tetap false sampai diverifikasi lewat {@link #activate}).
     */
    @Transactional
    public TotpSetupResponse setup(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        String secret = secretGenerator.generate();
        user.setTotpSecret(secret);
        user.setTotpEnabled(false);
        userRepository.save(user);

        QrData data = new QrData.Builder()
                .label(user.getEmail())
                .secret(secret)
                .issuer(ISSUER)
                .algorithm(HashingAlgorithm.SHA1)
                .digits(6)
                .period(30)
                .build();

        String qrDataUri;
        try {
            qrDataUri = Utils.getDataUriForImage(qrGenerator.generate(data), qrGenerator.getImageMimeType());
        } catch (QrGenerationException e) {
            log.error("Gagal membuat QR TOTP untuk userId {}: {}", userId, e.getMessage());
            throw new BusinessException("Gagal membuat QR code 2FA");
        }

        return TotpSetupResponse.builder()
                .qrDataUri(qrDataUri)
                .secret(secret)
                .otpauthUrl(data.getUri())
                .build();
    }

    /** Verifikasi kode pertama lalu aktifkan 2FA. */
    @Transactional
    public void activate(Long userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        if (user.getTotpSecret() == null || user.getTotpSecret().isBlank()) {
            throw new BusinessException("Belum ada secret 2FA. Mulai ulang proses aktivasi.");
        }
        assertValidCode(user.getTotpSecret(), code);
        user.setTotpEnabled(true);
        userRepository.save(user);
        log.info("2FA diaktifkan untuk userId {}", userId);
    }

    /** Verifikasi kode lalu nonaktifkan 2FA dan hapus secret. */
    @Transactional
    public void disable(Long userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        if (!Boolean.TRUE.equals(user.getTotpEnabled()) || user.getTotpSecret() == null) {
            throw new BusinessException("2FA belum aktif");
        }
        assertValidCode(user.getTotpSecret(), code);
        user.setTotpEnabled(false);
        user.setTotpSecret(null);
        userRepository.save(user);
        log.info("2FA dinonaktifkan untuk userId {}", userId);
    }

    /** Validasi kode untuk gate login (2FA harus sudah aktif). */
    @Transactional(readOnly = true)
    public void verifyLogin(Long userId, String code) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        if (!Boolean.TRUE.equals(user.getTotpEnabled()) || user.getTotpSecret() == null) {
            throw new BusinessException("2FA belum aktif untuk akun ini");
        }
        assertValidCode(user.getTotpSecret(), code);
    }

    private void assertValidCode(String secret, String code) {
        if (code == null || !codeVerifier.isValidCode(secret, code.trim())) {
            throw new BusinessException("Kode Google Authenticator tidak valid");
        }
    }

    // ===== Recovery via email (HP authenticator hilang) =====

    /**
     * Kirim email berisi link untuk menonaktifkan 2FA. Hanya berlaku bila 2FA
     * aktif; jika tidak, no-op (tidak ada yang perlu di-reset).
     */
    @Transactional
    public void requestReset(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        if (!Boolean.TRUE.equals(user.getTotpEnabled())) {
            log.info("Permintaan reset 2FA diabaikan: 2FA tidak aktif untuk userId {}", userId);
            return;
        }

        resetTokenRepository.invalidateAllByUserId(user.getId());

        String rawToken = generateSecureToken();
        TotpResetToken token = TotpResetToken.builder()
                .user(user)
                .token(rawToken)
                .expiredAt(LocalDateTime.now().plusMinutes(resetExpirationMinutes))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();
        resetTokenRepository.save(token);

        String base = frontendUrl == null ? "" : frontendUrl.replaceAll("/+$", "");
        String url = base + "/totp-reset?token=" + rawToken;
        emailService.sendTotpResetEmail(user.getEmail(), user.getNama(), url);
        log.info("Token reset 2FA dibuat untuk userId {}", user.getId());
    }

    /** Validasi token reset lalu nonaktifkan 2FA dan hapus secret. */
    @Transactional
    public void confirmReset(String tokenValue) {
        TotpResetToken token = resetTokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new BusinessException("Token tidak valid"));
        if (Boolean.TRUE.equals(token.getUsed())) {
            throw new BusinessException("Token sudah digunakan");
        }
        if (token.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Token sudah kadaluarsa");
        }

        User user = token.getUser();
        user.setTotpEnabled(false);
        user.setTotpSecret(null);
        userRepository.save(user);

        token.setUsed(true);
        resetTokenRepository.save(token);
        resetTokenRepository.invalidateAllByUserId(user.getId());
        log.info("2FA di-reset via email untuk userId {}", user.getId());
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
