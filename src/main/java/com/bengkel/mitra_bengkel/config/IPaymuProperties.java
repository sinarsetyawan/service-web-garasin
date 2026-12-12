package com.bengkel.mitra_bengkel.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * Konfigurasi kredensial & endpoint iPaymu (payment gateway).
 * Set via environment variable (lihat .env.example). Mengikuti pola {@code JwtUtil}.
 */
@Slf4j
@Getter
@Component
public class IPaymuProperties {

    @Value("${ipaymu.va:}")
    private String va;

    @Value("${ipaymu.api-key:}")
    private String apiKey;

    /** Base URL tanpa trailing slash. Sandbox: https://sandbox.ipaymu.com, Prod: https://my.ipaymu.com */
    @Value("${ipaymu.base-url:https://sandbox.ipaymu.com}")
    private String baseUrl;

    /** URL halaman yang dituju setelah user selesai/kembali dari halaman bayar iPaymu. */
    @Value("${ipaymu.return-url:}")
    private String returnUrl;

    /** URL webhook backend yang dipanggil iPaymu untuk notifikasi status pembayaran. */
    @Value("${ipaymu.notify-url:}")
    private String notifyUrl;

    /** URL halaman yang dituju bila user membatalkan pembayaran. */
    @Value("${ipaymu.cancel-url:}")
    private String cancelUrl;

    /**
     * Daftar IP notify iPaymu yang diizinkan menembak endpoint callback (dipisah koma).
     * Bila kosong, cek IP dilewati (fail-open) — berguna untuk dev/ngrok.
     */
    @Value("${ipaymu.allowed-ips:}")
    private String allowedIps;

    /**
     * Bila true, header X-Signature pada callback diverifikasi sebelum diproses.
     * Default false: iPaymu tidak mendokumentasikan skema signing untuk notify_url,
     * dan formula ini (dipinjam dari signing request kita ke iPaymu) selalu mismatch
     * sehingga menolak semua callback asli. Keamanan tetap dijaga oleh
     * {@link com.bengkel.mitra_bengkel.service.IPaymuService#checkTransaction} (verifikasi
     * balik ke API iPaymu sebelum status tagihan diubah).
     */
    @Value("${ipaymu.verify-callback-signature:false}")
    private boolean verifyCallbackSignature;

    /** True bila kredensial (va + api-key) sudah dikonfigurasi. */
    public boolean isConfigured() {
        return va != null && !va.isBlank() && apiKey != null && !apiKey.isBlank();
    }

    /** Daftar IP yang diizinkan (hasil split {@code allowedIps}); kosong = tanpa pembatasan. */
    public List<String> getAllowedIpList() {
        if (allowedIps == null || allowedIps.isBlank()) {
            return List.of();
        }
        return Arrays.stream(allowedIps.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    @PostConstruct
    void logStatus() {
        if (isConfigured()) {
            log.info("iPaymu dikonfigurasi: baseUrl={}, va={}", baseUrl, va);
        } else {
            log.warn("iPaymu BELUM dikonfigurasi (IPAYMU_VA / IPAYMU_API_KEY kosong). "
                    + "Pembayaran online tagihan platform tidak aktif.");
        }
    }
}
