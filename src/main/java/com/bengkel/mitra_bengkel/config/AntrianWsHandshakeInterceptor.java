package com.bengkel.mitra_bengkel.config;

import com.bengkel.mitra_bengkel.util.JwtUtil;
import com.bengkel.mitra_bengkel.websocket.AntrianWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Validasi JWT pada handshake WebSocket. Token diambil dari query param ?token=
 * (cookie HttpOnly tidak praktis untuk WS cross-origin). perusahaanId & cabangId
 * di-extract dan disimpan ke session attributes untuk routing broadcast.
 */
@Component
@RequiredArgsConstructor
public class AntrianWsHandshakeInterceptor implements HandshakeInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AntrianWsHandshakeInterceptor.class);

    private final JwtUtil jwtUtil;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = null;
        if (request instanceof ServletServerHttpRequest servletRequest) {
            token = servletRequest.getServletRequest().getParameter("token");
        }

        if (token == null || token.isBlank() || !jwtUtil.validateToken(token)) {
            log.warn("WS handshake ditolak: token tidak valid/absen");
            return false;
        }

        Long perusahaanId = jwtUtil.extractPerusahaanId(token);
        if (perusahaanId == null) {
            log.warn("WS handshake ditolak: token tanpa perusahaan_id");
            return false;
        }
        attributes.put(AntrianWebSocketHandler.ATTR_PERUSAHAAN_ID, perusahaanId);

        Long cabangId = jwtUtil.extractCabangId(token);
        if (cabangId == null) {
            log.warn("WS handshake ditolak: token tanpa cabang_id");
            return false;
        }
        attributes.put(AntrianWebSocketHandler.ATTR_CABANG_ID, cabangId);
        attributes.put("email", jwtUtil.extractEmail(token));
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }
}
