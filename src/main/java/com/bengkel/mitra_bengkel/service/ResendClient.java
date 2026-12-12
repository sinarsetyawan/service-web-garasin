package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.config.ResendProperties;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Wrapper tipis di atas SDK Resend untuk mengirim email HTML.
 * <p>
 * Kelas ini <b>melempar</b> {@link BusinessException} bila gagal — pemanggil
 * ({@code EmailService}) yang bertanggung jawab menelan error, karena pengirimannya
 * fire-and-forget dan tidak boleh menggagalkan request.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ResendClient {

    private final Resend resend;
    private final ResendProperties props;

    public void sendHtml(String to, String subject, String html) {
        if (!props.isConfigured()) {
            throw new BusinessException("Resend belum dikonfigurasi (RESEND_API_KEY kosong)");
        }

        CreateEmailOptions params = CreateEmailOptions.builder()
                .from(props.getFrom())
                .to(to)
                .subject(subject)
                .html(html)
                .build();

        try {
            CreateEmailResponse resp = resend.emails().send(params);
            log.info("Email terkirim via Resend: id={}, to={}", resp.getId(), to);
        } catch (ResendException e) {
            log.error("Resend menolak pengiriman ke {} (status={}, error={}): {}",
                    to, e.getStatusCode(), e.getErrorName(), e.getMessage());
            throw new BusinessException("Gagal mengirim email via Resend: " + e.getMessage(), e);
        }
    }
}
