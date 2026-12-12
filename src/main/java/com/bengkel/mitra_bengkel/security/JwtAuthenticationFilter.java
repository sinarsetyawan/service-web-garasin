package com.bengkel.mitra_bengkel.security;

import com.bengkel.mitra_bengkel.util.CookieUtil;
import com.bengkel.mitra_bengkel.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final CookieUtil cookieUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String email = null;
        String jwt = cookieUtil.extractCookie(request, CookieUtil.ACCESS_TOKEN_COOKIE);

        if (jwt != null && !jwt.isBlank()) {
            try {
                email = jwtUtil.extractEmail(jwt);
            } catch (Exception e) {
                log.error("Error extracting email from JWT cookie: {}", e.getMessage());
            }
        }

        // If email is extracted and no authentication is set in SecurityContext
        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Check if token is blacklisted
            if (jwtUtil.isTokenBlacklisted(jwt)) {
                log.warn("Attempted access with blacklisted token for user: {}", email);
                filterChain.doFilter(request, response);
                return;
            }

            // Validate the token
            if (jwtUtil.validateToken(jwt)) {
                String role = jwtUtil.extractRole(jwt);
                Long userId = jwtUtil.extractUserId(jwt);
                Long perusahaanId = jwtUtil.extractPerusahaanId(jwt);
                Long cabangId = jwtUtil.extractCabangId(jwt);
                boolean mfaVerified = jwtUtil.extractMfa(jwt);
                Long loginAt = jwtUtil.extractLoginAt(jwt);

                // Gate 2FA: token dengan mfa=false hanya diterbitkan untuk SuperAdmin yang
                // mengaktifkan TOTP dan belum verifikasi sesi ini. Blokir semua request
                // kecuali endpoint yang dibutuhkan untuk menyelesaikan verifikasi.
                if (!mfaVerified && !isMfaExempt(request)) {
                    log.warn("Akses ditolak (MFA belum diverifikasi) untuk user {} ke {}", email,
                            request.getRequestURI());
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json");
                    response.getWriter().write(
                            "{\"status\":false,\"message\":\"Verifikasi 2FA diperlukan\",\"error\":\"MFA_REQUIRED\"}");
                    return;
                }

                // log.info("JWT Filter - Extracted from token: email={}, role={}, userId={}",
                // email, role, userId);

                // Create authentication token
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        email,
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role)));

                // Add userId and token to authentication details for easy access
                JwtAuthenticationDetails details = new JwtAuthenticationDetails(request, userId, role, jwt,
                        perusahaanId, cabangId, mfaVerified, loginAt);
                authToken.setDetails(details);

                // Set authentication in SecurityContext
                SecurityContextHolder.getContext().setAuthentication(authToken);

                // log.info("JWT authentication successful for user: {} with role: {},
                // authorities: {}",
                // email, role, authToken.getAuthorities());
                // log.info("Authentication set in SecurityContext: {}",
                // SecurityContextHolder.getContext().getAuthentication() != null);
            } else {
                log.warn("JWT token validation failed for user: {}", email);
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Endpoint yang tetap boleh diakses saat sesi belum lolos gate 2FA:
     * menyelesaikan verifikasi, membaca profil (untuk render gate), dan logout.
     * OPTIONS (preflight) selalu dibiarkan lewat.
     */
    private boolean isMfaExempt(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.equals("/api/auth/totp/verify")
                || path.equals("/api/auth/totp/reset/request")
                || path.equals("/api/auth/me")
                || path.equals("/api/auth/logout")
                // Verifikasi email harus bisa selesai lebih dulu, sebelum gate 2FA.
                // Konsisten dengan exclude di WebConfig (EmailVerifiedInterceptor).
                || path.equals("/api/auth/email-otp/send")
                || path.equals("/api/auth/email-otp/verify");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();

        // Skip JWT filter for public endpoints only
        return path.equals("/api/auth/register") ||
                path.equals("/api/auth/login") ||
                path.equals("/api/auth/refresh") ||
                path.equals("/api/auth/google-auth") ||
                path.equals("/api/auth/totp/reset/confirm") ||
                path.startsWith("/swagger-ui/") ||
                path.startsWith("/v3/api-docs") ||
                path.startsWith("/api-docs") ||
                path.startsWith("/swagger-ui.html") ||
                path.equals("/") ||
                path.startsWith("/public/");
    }
}