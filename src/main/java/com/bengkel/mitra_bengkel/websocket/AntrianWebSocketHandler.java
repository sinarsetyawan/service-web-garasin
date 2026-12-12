package com.bengkel.mitra_bengkel.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Native WebSocket handler untuk display antrian realtime.
 * Sesi dikelompokkan per-perusahaan lalu per-cabang (multi-tenant) — broadcast
 * hanya menjangkau client pada cabang yang sama. perusahaanId & cabangId di-inject
 * ke session attributes oleh {@link com.bengkel.mitra_bengkel.config.AntrianWsHandshakeInterceptor}.
 */
@Component
public class AntrianWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(AntrianWebSocketHandler.class);

    public static final String ATTR_PERUSAHAAN_ID = "perusahaanId";
    public static final String ATTR_CABANG_ID = "cabangId";

    // perusahaanId -> (cabangId -> sesi aktif)
    private final Map<Long, Map<Long, Set<WebSocketSession>>> sessionsByPerusahaanCabang = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long perusahaanId = resolvePerusahaanId(session);
        Long cabangId = resolveCabangId(session);
        if (perusahaanId == null || cabangId == null) {
            // Tanpa konteks perusahaan/cabang tidak bisa di-route — tutup koneksi.
            try {
                session.close(CloseStatus.POLICY_VIOLATION);
            } catch (IOException ignored) {
            }
            return;
        }
        Set<WebSocketSession> set = sessionsByPerusahaanCabang
                .computeIfAbsent(perusahaanId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(cabangId, k -> ConcurrentHashMap.newKeySet());
        set.add(session);
        log.info("WS antrian connected: sessionId={}, perusahaanId={}, cabangId={}, totalSesi={}",
                session.getId(), perusahaanId, cabangId, set.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long perusahaanId = resolvePerusahaanId(session);
        Long cabangId = resolveCabangId(session);
        if (perusahaanId != null && cabangId != null) {
            Map<Long, Set<WebSocketSession>> byCabang = sessionsByPerusahaanCabang.get(perusahaanId);
            if (byCabang != null) {
                Set<WebSocketSession> set = byCabang.get(cabangId);
                if (set != null) {
                    set.remove(session);
                    if (set.isEmpty()) {
                        byCabang.remove(cabangId);
                    }
                }
                if (byCabang.isEmpty()) {
                    sessionsByPerusahaanCabang.remove(perusahaanId);
                }
            }
        }
        log.info("WS antrian closed: sessionId={}, perusahaanId={}, cabangId={}, status={}",
                session.getId(), perusahaanId, cabangId, status);
    }

    /**
     * Kirim payload JSON ke semua sesi pada cabang tertentu dalam perusahaan tertentu.
     */
    public void broadcast(Long perusahaanId, Long cabangId, String json) {
        if (perusahaanId == null || cabangId == null) {
            return;
        }
        Map<Long, Set<WebSocketSession>> byCabang = sessionsByPerusahaanCabang.get(perusahaanId);
        if (byCabang == null) {
            return;
        }
        Set<WebSocketSession> set = byCabang.get(cabangId);
        if (set == null || set.isEmpty()) {
            return;
        }
        TextMessage message = new TextMessage(json);
        for (WebSocketSession session : set) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(message);
                }
            } catch (Exception e) {
                log.warn("Gagal kirim WS ke sessionId={}: {}", session.getId(), e.getMessage());
            }
        }
    }

    private Long resolvePerusahaanId(WebSocketSession session) {
        Object value = session.getAttributes().get(ATTR_PERUSAHAAN_ID);
        return value instanceof Long ? (Long) value : null;
    }

    private Long resolveCabangId(WebSocketSession session) {
        Object value = session.getAttributes().get(ATTR_CABANG_ID);
        return value instanceof Long ? (Long) value : null;
    }
}
