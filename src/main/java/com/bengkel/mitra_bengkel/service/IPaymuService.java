package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.config.IPaymuProperties;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.TagihanPlatform;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.util.IPaymuSignatureUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Klien iPaymu API v2 (redirect payment page + cek status transaksi).
 *
 * <p>Body JSON yang dikirim harus identik dengan yang di-hash untuk signature,
 * maka body diserialisasi sekali lalu dikirim sebagai string mentah.
 */
@Service
@RequiredArgsConstructor
public class IPaymuService {

    private static final Logger log = LoggerFactory.getLogger(IPaymuService.class);

    private final IPaymuProperties props;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /** Hasil pembuatan sesi pembayaran. */
    public record PaymentSession(String sessionId, String url) {
    }

    /**
     * Hasil cek status transaksi. {@code via}=metode (qris/va/...), {@code channel}=channel spesifik,
     * {@code amount}=nominal transaksi terverifikasi (untuk dicocokkan dengan tagihan).
     */
    public record TransactionStatus(boolean success, String statusDesc, String via, String channel,
                                    BigDecimal amount) {
    }

    /**
     * Buat sesi pembayaran (redirect payment page) untuk sebuah tagihan.
     *
     * @param paymentMethod bila non-blank, mengunci halaman bayar iPaymu ke metode tsb
     *                      (mis. "qris", "va"); bila null/blank, semua metode ditampilkan.
     */
    public PaymentSession createPayment(TagihanPlatform tagihan, String paymentMethod) {
        if (!props.isConfigured()) {
            throw new BusinessException("Gateway pembayaran iPaymu belum dikonfigurasi");
        }

        Perusahaan perusahaan = tagihan.getPerusahaan();
        BigDecimal amount = tagihan.getTotalFeePlatform() != null
                ? tagihan.getTotalFeePlatform() : BigDecimal.ZERO;
        String invoice = tagihan.getInvoiceNumber() != null
                ? tagihan.getInvoiceNumber() : ("TAGIHAN-" + tagihan.getId());
        String description = "Tagihan Fee Platform " + invoice;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("product", List.of(description));
        body.put("qty", List.of(1));
        // iPaymu (IDR) memakai nominal bulat tanpa desimal.
        body.put("price", List.of(amount.setScale(0, RoundingMode.HALF_UP).longValueExact()));
        body.put("description", List.of(description));
        body.put("referenceId", invoice);
        if (paymentMethod != null && !paymentMethod.isBlank()) {
            // Kunci halaman bayar iPaymu ke satu metode (mis. qris / va).
            body.put("paymentMethod", paymentMethod);
        }
        body.put("returnUrl", props.getReturnUrl());
        body.put("notifyUrl", props.getNotifyUrl());
        body.put("cancelUrl", props.getCancelUrl());
        if (perusahaan != null) {
            body.put("buyerName", nullSafe(perusahaan.getNamaPerusahaan()));
            body.put("buyerEmail", nullSafe(perusahaan.getEmailOwner()));
            body.put("buyerPhone", nullSafe(perusahaan.getTelepon()));
        }

        JsonNode data = post("/api/v2/payment", body);
        String sessionId = data.path("SessionID").asText(null);
        String url = data.path("Url").asText(null);
        if (sessionId == null || url == null) {
            throw new BusinessException("Respon iPaymu tidak mengandung SessionID/Url");
        }
        log.info("iPaymu payment session dibuat: invoice={}, sessionId={}", invoice, sessionId);
        return new PaymentSession(sessionId, url);
    }

    /**
     * Cek status transaksi berdasarkan transactionId (trx_id dari callback).
     */
    public TransactionStatus checkTransaction(String transactionId) {
        if (!props.isConfigured()) {
            throw new BusinessException("Gateway pembayaran iPaymu belum dikonfigurasi");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("transactionId", transactionId);

        JsonNode data = post("/api/v2/transaction", body);
        // iPaymu: Status numeric (1 = berhasil) + StatusDesc string.
        String statusDesc = data.path("StatusDesc").asText("");
        int statusCode = data.path("Status").asInt(-99);
        boolean success = statusCode == 1 || "berhasil".equalsIgnoreCase(statusDesc);
        // Metode & channel aktual yang dipakai pembayar (sumber terverifikasi).
        String via = data.path("Via").asText(null);
        String channel = data.path("Channel").asText(null);
        // Nominal transaksi terverifikasi (untuk dicocokkan dengan totalFeePlatform).
        // Catatan: konfirmasi nama field via log node Data saat testing pertama.
        BigDecimal amount = parseAmount(data.path("Amount"));
        log.info("iPaymu cek transaksi: trxId={}, status={}, statusDesc={}, via={}, channel={}, amount={}",
                transactionId, statusCode, statusDesc, via, channel, amount);
        return new TransactionStatus(success, statusDesc, via, channel, amount);
    }

    private static BigDecimal parseAmount(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        try {
            String raw = node.asText("").trim();
            return raw.isEmpty() ? null : new BigDecimal(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Verifikasi header {@code X-Signature} callback iPaymu atas raw body (constant-time).
     * Formula sama dengan signature request API: {@code METHOD:VA:sha256(rawBody):APIKEY} → HMAC-SHA256.
     */
    public boolean verifyCallbackSignature(String rawBody, String receivedSignature) {
        if (!props.isConfigured() || receivedSignature == null || receivedSignature.isBlank()) {
            return false;
        }
        String expected = IPaymuSignatureUtil.buildSignature(
                "POST", props.getVa(), props.getApiKey(), rawBody != null ? rawBody : "");
        boolean match = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                receivedSignature.getBytes(StandardCharsets.UTF_8));
        if (!match) {
            log.warn("Signature callback iPaymu tidak cocok: expected={}, received={}", expected, receivedSignature);
        }
        return match;
    }

    /** True bila {@code clientIp} diizinkan menembak callback; allowlist kosong = diizinkan (fail-open). */
    public boolean isCallbackIpAllowed(String clientIp) {
        List<String> allow = props.getAllowedIpList();
        if (allow.isEmpty()) {
            return true;
        }
        return clientIp != null && allow.contains(clientIp.trim());
    }

    /**
     * Kirim POST ber-signature ke iPaymu dan kembalikan node "Data" dari respon.
     */
    private JsonNode post(String path, Map<String, Object> body) {
        String jsonBody;
        try {
            jsonBody = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new BusinessException("Gagal menyiapkan request iPaymu");
        }

        String va = props.getVa();
        String signature = IPaymuSignatureUtil.buildSignature("POST", va, props.getApiKey(), jsonBody);
        String timestamp = IPaymuSignatureUtil.timestamp();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("va", va);
        headers.set("signature", signature);
        headers.set("timestamp", timestamp);

        String url = props.getBaseUrl() + path;
        try {
            ResponseEntity<String> resp = restTemplate.postForEntity(
                    url, new HttpEntity<>(jsonBody, headers), String.class);
            JsonNode root = objectMapper.readTree(resp.getBody());
            boolean ok = root.path("Success").asBoolean(false) || root.path("Status").asInt(0) == 200;
            if (!ok) {
                String message = root.path("Message").asText("Permintaan iPaymu gagal");
                log.warn("iPaymu menolak request {}: {}", path, message);
                throw new BusinessException("iPaymu: " + message);
            }
            return root.path("Data");
        } catch (RestClientException e) {
            log.error("Gagal menghubungi iPaymu {}: {}", path, e.getMessage());
            throw new BusinessException("Gagal menghubungi gateway pembayaran iPaymu");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error memproses respon iPaymu {}: {}", path, e.getMessage());
            throw new BusinessException("Respon gateway pembayaran tidak valid");
        }
    }

    private static String nullSafe(String s) {
        return s != null ? s : "";
    }
}
