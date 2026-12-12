package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimitService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);

    @Value("${app.rate-limit.login-attempts:5}")
    private int loginAttempts;

    @Value("${app.rate-limit.login-window-seconds:60}")
    private int loginWindowSeconds;

    @Value("${app.rate-limit.reset-attempts:3}")
    private int resetAttempts;

    @Value("${app.rate-limit.reset-window-seconds:3600}")
    private int resetWindowSeconds;

    @Value("${app.rate-limit.verify-attempts:3}")
    private int verifyAttempts;

    @Value("${app.rate-limit.verify-window-seconds:3600}")
    private int verifyWindowSeconds;

    @Value("${app.rate-limit.write-attempts:100}")
    private int writeAttempts;

    @Value("${app.rate-limit.write-window-seconds:60}")
    private int writeWindowSeconds;

    private Cache<String, Bucket> loginBuckets;
    private Cache<String, Bucket> resetBuckets;
    private Cache<String, Bucket> verifyBuckets;
    private Cache<String, Bucket> writeBuckets;

    @PostConstruct
    public void init() {
        this.loginBuckets = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(10))
                .maximumSize(10_000)
                .build();
        this.resetBuckets = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofHours(2))
                .maximumSize(10_000)
                .build();
        this.verifyBuckets = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofHours(2))
                .maximumSize(10_000)
                .build();
        this.writeBuckets = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(2))
                .maximumSize(10_000)
                .build();
    }

    public void checkLoginRate(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        String key = username.trim().toLowerCase();
        Bucket bucket = loginBuckets.get(key, k -> newLoginBucket());

        if (!bucket.tryConsume(1)) {
            log.warn("Rate limit exceeded for login: {}", key);
            throw new BusinessException(
                    "Terlalu banyak percobaan login. Coba lagi dalam beberapa saat.");
        }
    }

    public void checkResetPasswordRate(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        String key = email.trim().toLowerCase();
        Bucket bucket = resetBuckets.get(key, k -> newResetBucket());

        if (!bucket.tryConsume(1)) {
            log.warn("Rate limit exceeded for reset password: {}", key);
            throw new BusinessException(
                    "Terlalu banyak permintaan reset password. Coba lagi nanti.");
        }
    }

    public void checkVerificationEmailRate(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        String key = email.trim().toLowerCase();
        Bucket bucket = verifyBuckets.get(key, k -> newVerifyBucket());

        if (!bucket.tryConsume(1)) {
            log.warn("Rate limit exceeded for email verification: {}", key);
            throw new BusinessException(
                    "Terlalu banyak permintaan verifikasi email. Coba lagi nanti.");
        }
    }

    /**
     * Batasi laju request tulis (POST/PUT/PATCH/DELETE) per user. Berbeda dari
     * method lain, ini mengembalikan boolean (tanpa melempar exception) agar pemanggil
     * (JwtInterceptor) bisa menulis respons 429 sendiri secara konsisten.
     *
     * @param userId ID user pemegang token
     * @return true bila request masih di bawah limit, false bila sudah melewati
     */
    public boolean tryConsumeWrite(Long userId) {
        if (userId == null) {
            return true;
        }
        String key = String.valueOf(userId);
        Bucket bucket = writeBuckets.get(key, k -> newWriteBucket());

        boolean allowed = bucket.tryConsume(1);
        if (!allowed) {
            log.warn("Rate limit exceeded for write ops: userId={}", key);
        }
        return allowed;
    }

    private Bucket newLoginBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(loginAttempts)
                .refillIntervally(loginAttempts, Duration.ofSeconds(loginWindowSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket newResetBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(resetAttempts)
                .refillIntervally(resetAttempts, Duration.ofSeconds(resetWindowSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket newVerifyBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(verifyAttempts)
                .refillIntervally(verifyAttempts, Duration.ofSeconds(verifyWindowSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket newWriteBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(writeAttempts)
                .refillIntervally(writeAttempts, Duration.ofSeconds(writeWindowSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }
}
