package com.bengkel.mitra_bengkel.config;

import com.bengkel.mitra_bengkel.websocket.AntrianWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.util.List;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final AntrianWebSocketHandler antrianWebSocketHandler;
    private final AntrianWsHandshakeInterceptor antrianWsHandshakeInterceptor;

    // Origin yang diizinkan untuk handshake WS. Default mencakup port dev display app (3002).
    // Override via APP_WS_ALLOWED_ORIGINS (comma-separated).
    @Value("${app.ws.allowed-origins:http://localhost:3000,http://localhost:3001,http://localhost:3002,http://127.0.0.1:3002}")
    private List<String> allowedOrigins;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(antrianWebSocketHandler, "/ws/antrian")
                .addInterceptors(antrianWsHandshakeInterceptor)
                .setAllowedOrigins(allowedOrigins.toArray(new String[0]));
    }
}
