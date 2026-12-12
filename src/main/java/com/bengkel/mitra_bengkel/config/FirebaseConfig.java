package com.bengkel.mitra_bengkel.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Inisialisasi Firebase Admin SDK untuk Cloud Messaging (FCM).
 *
 * <p>Bean {@link FirebaseMessaging} hanya dibuat ketika {@code fcm.enabled=true}.
 * Dengan demikian aplikasi tetap bisa start di dev tanpa kredensial Firebase —
 * {@code FcmService} akan no-op saat bean ini absen.
 */
@Configuration
@ConditionalOnProperty(name = "fcm.enabled", havingValue = "true")
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${fcm.service-account-path:}")
    private String serviceAccountPath;

    @Bean
    public FirebaseMessaging firebaseMessaging() throws Exception {
        if (serviceAccountPath == null || serviceAccountPath.isBlank()) {
            throw new IllegalStateException(
                    "fcm.enabled=true tetapi fcm.service-account-path kosong. " +
                            "Set FCM_SERVICE_ACCOUNT_PATH ke path JSON service account Firebase.");
        }
        try (InputStream sa = new FileInputStream(serviceAccountPath)) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(sa))
                    .build();
            FirebaseApp app = FirebaseApp.getApps().isEmpty()
                    ? FirebaseApp.initializeApp(options)
                    : FirebaseApp.getInstance();
            log.info("FirebaseApp diinisialisasi dari {}", serviceAccountPath);
            return FirebaseMessaging.getInstance(app);
        }
    }
}
