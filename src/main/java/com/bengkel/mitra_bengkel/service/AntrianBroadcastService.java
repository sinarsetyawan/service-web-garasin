package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.antrian.AntrianResponse;
import com.bengkel.mitra_bengkel.websocket.AntrianWebSocketHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Membungkus event antrian menjadi payload JSON dan mem-broadcast ke client WS
 * dalam perusahaan terkait. Dipanggil dari {@link AntrianService} setelah perubahan data.
 */
@Service
@RequiredArgsConstructor
public class AntrianBroadcastService {

    private static final Logger log = LoggerFactory.getLogger(AntrianBroadcastService.class);

    public static final String TYPE_CREATED = "ANTRIAN_CREATED";
    public static final String TYPE_UPDATED = "ANTRIAN_UPDATED";
    public static final String TYPE_CALLING = "ANTRIAN_CALLING";
    public static final String TYPE_RECALL = "ANTRIAN_RECALL";
    public static final String TYPE_DELETED = "ANTRIAN_DELETED";

    private final AntrianWebSocketHandler handler;
    private final ObjectMapper objectMapper;

    public void broadcast(Long perusahaanId, Long cabangId, String type, AntrianResponse antrian) {
        if (perusahaanId == null || cabangId == null) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("type", type);
            payload.put("antrian", antrian);
            handler.broadcast(perusahaanId, cabangId, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("Gagal broadcast antrian (type={}): {}", type, e.getMessage());
        }
    }

    public void broadcastDeleted(Long perusahaanId, Long cabangId, Long antrianId) {
        if (perusahaanId == null || cabangId == null || antrianId == null) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("type", TYPE_DELETED);
            payload.put("antrian", Map.of("id", antrianId));
            handler.broadcast(perusahaanId, cabangId, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("Gagal broadcast antrian deleted: {}", e.getMessage());
        }
    }
}
