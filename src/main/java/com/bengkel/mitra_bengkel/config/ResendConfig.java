package com.bengkel.mitra_bengkel.config;

import com.resend.Resend;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Bean client Resend. Objek {@link Resend} thread-safe sehingga cukup dibuat sekali,
 * tidak perlu diinstansiasi tiap kali kirim email.
 * <p>
 * Bean tetap dibuat walau API key kosong; guard-nya ada di {@code ResendClient}.
 */
@Configuration
public class ResendConfig {

    @Bean
    public Resend resend(ResendProperties props) {
        return new Resend(props.getApiKey());
    }
}
