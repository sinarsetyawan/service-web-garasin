package com.bengkel.mitra_bengkel.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CookieUtil {

    public static final String ACCESS_TOKEN_COOKIE = "ACCESS_TOKEN";
    public static final String REFRESH_TOKEN_COOKIE = "REFRESH_TOKEN";

    private final JwtUtil jwtUtil;

    @Value("${app.cookie.secure:false}")
    private boolean secure;

    @Value("${app.cookie.refresh-path:/api/auth}")
    private String refreshPath;

    public CookieUtil(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    public void addAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        addAccessCookie(response, accessToken);
        addRefreshCookie(response, refreshToken);
    }

    public void addAccessCookie(HttpServletResponse response, String accessToken) {
        int maxAgeSec = Math.toIntExact(jwtUtil.getExpiration() / 1000);
        response.addHeader("Set-Cookie", buildCookie(
                ACCESS_TOKEN_COOKIE, accessToken, "/", maxAgeSec));
    }

    public void addRefreshCookie(HttpServletResponse response, String refreshToken) {
        int maxAgeSec = Math.toIntExact(jwtUtil.getRefreshExpiration() / 1000);
        response.addHeader("Set-Cookie", buildCookie(
                REFRESH_TOKEN_COOKIE, refreshToken, refreshPath, maxAgeSec));
    }

    public void clearAuthCookies(HttpServletResponse response) {
        response.addHeader("Set-Cookie", buildCookie(ACCESS_TOKEN_COOKIE, "", "/", 0));
        response.addHeader("Set-Cookie", buildCookie(REFRESH_TOKEN_COOKIE, "", refreshPath, 0));
    }

    public String extractCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String buildCookie(String name, String value, String path, int maxAgeSec) {
        StringBuilder sb = new StringBuilder();
        sb.append(name).append('=').append(value);
        sb.append("; Path=").append(path);
        sb.append("; HttpOnly");
        sb.append("; SameSite=Lax");
        sb.append("; Max-Age=").append(maxAgeSec);
        if (secure) {
            sb.append("; Secure");
        }
        return sb.toString();
    }
}
