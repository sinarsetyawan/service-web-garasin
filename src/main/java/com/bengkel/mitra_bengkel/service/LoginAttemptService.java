package com.bengkel.mitra_bengkel.service;

import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class LoginAttemptService {

    private final Map<String, LoginAttempt> loginAttempts = new ConcurrentHashMap<>();

    @Data
    @Builder
    private static class LoginAttempt {
        private int attempts;
        private LocalDateTime lastAttempt;
        private LocalDateTime lockExpiration;
    }

    /**
     * Mencatat kegagalan login dan mengembalikan sisa waktu blokir jika ada.
     * @param email Email yang gagal login
     */
    public void loginFailed(String email) {
        LoginAttempt attempt = loginAttempts.getOrDefault(email, LoginAttempt.builder()
                .attempts(0)
                .lastAttempt(LocalDateTime.now())
                .build());

        attempt.setAttempts(attempt.getAttempts() + 1);
        attempt.setLastAttempt(LocalDateTime.now());

        int count = attempt.getAttempts();
        LocalDateTime lockUntil = null;

        if (count == 5) {
            lockUntil = LocalDateTime.now().plusSeconds(30);
        } else if (count == 6) {
            lockUntil = LocalDateTime.now().plusMinutes(2);
        } else if (count == 7) {
            lockUntil = LocalDateTime.now().plusMinutes(5);
        } else if (count >= 10) {
            lockUntil = LocalDateTime.now().plusMinutes(15);
        }

        if (lockUntil != null) {
            attempt.setLockExpiration(lockUntil);
            log.info("Email {} dikunci hingga {}", email, lockUntil);
        }

        loginAttempts.put(email, attempt);
    }

    /**
     * Mereset counter kegagalan login setelah login sukses.
     * @param email Email yang berhasil login
     */
    public void loginSucceeded(String email) {
        loginAttempts.remove(email);
    }

    /**
     * Memeriksa apakah email saat ini sedang diblokir.
     * @param email Email yang diperiksa
     * @return Waktu blokir tersisa dalam detik, atau 0 jika tidak diblokir.
     */
    public long getBlockedSeconds(String email) {
        LoginAttempt attempt = loginAttempts.get(email);
        if (attempt == null || attempt.getLockExpiration() == null) {
            return 0;
        }

        if (LocalDateTime.now().isAfter(attempt.getLockExpiration())) {
            // Masa blokir sudah habis, tapi jangan hapus counter di sini agar skema berlanjut jika gagal lagi
            // Namun, jika sudah lewat dari 15 menit terakhir, kita biarkan mencoba
            return 0;
        }

        return java.time.Duration.between(LocalDateTime.now(), attempt.getLockExpiration()).getSeconds();
    }

    /**
     * Menghasilkan pesan kesalahan yang sesuai berdasarkan sisa waktu blokir.
     * @param seconds Sisa waktu blokir
     * @return Pesan kesalahan dalam bahasa Indonesia
     */
    public String getErrorMessage(long seconds) {
        if (seconds <= 0) return null;
        
        if (seconds >= 60) {
            long minutes = (seconds + 59) / 60; // Round up
            return String.format("Terlalu banyak percobaan login. Silakan coba lagi dalam %d menit.", minutes);
        } else {
            return String.format("Terlalu banyak percobaan login. Silakan coba lagi dalam %d detik.", seconds);
        }
    }
}
