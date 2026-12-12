package com.bengkel.mitra_bengkel.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Helper signature iPaymu API v2.
 *
 * <p>Rumus signature:
 * <ol>
 *   <li>bodyHash    = lowerHex(sha256(jsonBody))</li>
 *   <li>stringToSign = METHOD + ":" + VA + ":" + bodyHash + ":" + APIKEY</li>
 *   <li>signature   = lowerHex(hmacSha256(stringToSign, APIKEY))</li>
 * </ol>
 */
public final class IPaymuSignatureUtil {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private IPaymuSignatureUtil() {
    }

    /** Timestamp header iPaymu (format yyyyMMddHHmmss, waktu server). */
    public static String timestamp() {
        return LocalDateTime.now().format(TIMESTAMP_FORMAT);
    }

    /**
     * Bangun signature iPaymu.
     *
     * @param method   HTTP method uppercase (mis. "POST")
     * @param va       nomor VA merchant
     * @param apiKey   API key merchant
     * @param jsonBody body request persis seperti yang dikirim (string JSON)
     */
    public static String buildSignature(String method, String va, String apiKey, String jsonBody) {
        String bodyHash = sha256Hex(jsonBody);
        String stringToSign = method.toUpperCase() + ":" + va + ":" + bodyHash + ":" + apiKey;
        return hmacSha256Hex(stringToSign, apiKey);
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return toHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Gagal menghitung SHA-256", e);
        }
    }

    public static String hmacSha256Hex(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return toHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Gagal menghitung HMAC-SHA256", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
