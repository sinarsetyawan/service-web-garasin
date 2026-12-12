package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.config.IPaymuProperties;
import com.bengkel.mitra_bengkel.service.IPaymuService;
import com.bengkel.mitra_bengkel.service.TagihanPlatformService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Webhook publik untuk notifikasi pembayaran iPaymu.
 *
 * <p>Endpoint ini tidak diautentikasi via JWT (lihat SecurityConfig: permitAll),
 * sebab iPaymu tidak membawa token. Keaslian request diverifikasi berlapis:
 * <ol>
 *   <li>IP allowlist (opsional, via {@code ipaymu.allowed-ips}).</li>
 *   <li>Verifikasi header {@code X-Signature} atas raw body (opsional, via
 *       {@code ipaymu.verify-callback-signature}).</li>
 *   <li>Verifikasi balik ke API iPaymu (checkTransaction) sebelum status tagihan diubah —
 *       body callback mentah tidak dipercaya.</li>
 * </ol>
 */
@RestController
@RequestMapping("/api/payment/ipaymu")
@RequiredArgsConstructor
@Tag(name = "iPaymu Callback", description = "Webhook notifikasi pembayaran iPaymu")
public class IPaymuCallbackController {

    private static final Logger log = LoggerFactory.getLogger(IPaymuCallbackController.class);

    private final TagihanPlatformService tagihanPlatformService;
    private final IPaymuService iPaymuService;
    private final IPaymuProperties iPaymuProperties;

    @PostMapping("/callback")
    @Operation(summary = "Menerima notifikasi pembayaran dari iPaymu")
    public ResponseEntity<String> callback(
            @RequestBody(required = false) String rawBody,
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestHeader(value = "X-Timestamp", required = false) String timestamp,
            HttpServletRequest request) {

        String clientIp = resolveClientIp(request);

        // 1. IP allowlist (di-skip bila allowlist kosong).
        if (!iPaymuService.isCallbackIpAllowed(clientIp)) {
            log.warn("Callback iPaymu ditolak: IP tidak diizinkan ({})", clientIp);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Forbidden");
        }

        // 2. Verifikasi signature (di-skip bila dimatikan via config).
        if (iPaymuProperties.isVerifyCallbackSignature()
                && !iPaymuService.verifyCallbackSignature(rawBody, signature)) {
            log.warn("Callback iPaymu ditolak: signature tidak valid (ip={}, ts={})", clientIp, timestamp);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }

        Map<String, String> params = parseFormBody(rawBody);
        String trxId = params.get("trx_id");
        String referenceId = params.get("reference_id");
        String sid = params.get("sid");
        String status = params.get("status");
        log.info("Callback iPaymu diterima: trx_id={}, reference_id={}, sid={}, status={}, sourceIp={}",
                trxId, referenceId, sid, status, clientIp);

        try {
            tagihanPlatformService.handlePaymentCallback(trxId, referenceId, sid);
        } catch (Exception e) {
            // Jangan lempar error agar iPaymu tidak retry tak terbatas; cukup log.
            log.error("Gagal memproses callback iPaymu (trx_id={}): {}", trxId, e.getMessage(), e);
        }
        // Selalu balas 200 OK.
        return ResponseEntity.ok("OK");
    }

    /** IP klien sebenarnya: hop pertama X-Forwarded-For (di belakang ngrok/proxy) atau remote addr. */
    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    /** Parse body {@code application/x-www-form-urlencoded} menjadi map key→value. */
    private static Map<String, String> parseFormBody(String rawBody) {
        Map<String, String> params = new HashMap<>();
        if (rawBody == null || rawBody.isBlank()) {
            return params;
        }
        for (String pair : rawBody.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String key = eq >= 0 ? pair.substring(0, eq) : pair;
            String value = eq >= 0 ? pair.substring(eq + 1) : "";
            params.put(
                    URLDecoder.decode(key, StandardCharsets.UTF_8),
                    URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return params;
    }
}
