package com.bengkel.mitra_bengkel.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Pengirim push notification via Firebase Cloud Messaging.
 *
 * <p>Best-effort: setiap kegagalan ditangkap & di-log, tidak pernah melempar
 * exception agar tidak menggagalkan transaksi bisnis (mis. update antrian).
 * Bila bean {@link FirebaseMessaging} tidak tersedia ({@code fcm.enabled=false}),
 * method ini no-op.
 */
@Service
public class FcmService {

    private static final Logger log = LoggerFactory.getLogger(FcmService.class);

    private final ObjectProvider<FirebaseMessaging> firebaseMessagingProvider;

    public FcmService(ObjectProvider<FirebaseMessaging> firebaseMessagingProvider) {
        this.firebaseMessagingProvider = firebaseMessagingProvider;
    }

    @Async
    public void send(String deviceToken, String title, String message, String type, String referenceId) {
        if (deviceToken == null || deviceToken.isBlank()) {
            log.info("FCM dilewati: device token kosong (type={})", type);
            return;
        }
        FirebaseMessaging messaging = firebaseMessagingProvider.getIfAvailable();
        if (messaging == null) {
            log.info("FCM dilewati: FirebaseMessaging tidak aktif (fcm.enabled=false). type={}", type);
            return;
        }
        try {
            Map<String, String> data = new HashMap<>();
            data.put("type", type != null ? type : "");
            data.put("referenceId", referenceId != null ? referenceId : "");
            data.put("title", title != null ? title : "");
            data.put("message", message != null ? message : "");

            Message msg = Message.builder()
                    .setToken(deviceToken)
                    .setNotification(com.google.firebase.messaging.Notification.builder()
                            .setTitle(title)
                            .setBody(message)
                            .build())
                    .putAllData(data)
                    .build();

            String messageId = messaging.send(msg);
            log.info("FCM terkirim: type={}, messageId={}", type, messageId);
        } catch (Exception e) {
            log.error("Gagal mengirim FCM (type={}): {}", type, e.getMessage());
        }
    }
}
