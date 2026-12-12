package com.bengkel.mitra_bengkel.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Konfigurasi kredensial Resend (pengiriman email transaksional).
 * Set via environment variable (lihat .env.example). Mengikuti pola {@code IPaymuProperties}.
 */
@Slf4j
@Getter
@Component
public class ResendProperties {

    /** API key Resend (format re_xxx). Ambil di https://resend.com/api-keys */
    @Value("${resend.api-key:}")
    private String apiKey;

    /** Alamat pengirim; domain-nya wajib sudah terverifikasi di dashboard Resend. */
    @Value("${resend.from:Mitra Garasin <noreply@garasin.com>}")
    private String from;

    /** True bila API key sudah dikonfigurasi. */
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @PostConstruct
    void logStatus() {
        if (isConfigured()) {
            log.info("Resend dikonfigurasi: from={}", from);
        } else {
            log.warn("Resend BELUM dikonfigurasi (RESEND_API_KEY kosong). "
                    + "Email reset password, verifikasi, dan OTP tidak akan terkirim.");
        }
    }
}
