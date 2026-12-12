package com.bengkel.mitra_bengkel.config;

import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import com.bengkel.mitra_bengkel.util.JwtContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Gate verifikasi email: memblokir seluruh endpoint bisnis (/api/**) sampai
 * User.emailVerified == true. Melengkapi gate sisi frontend (EmailOtpGateModal)
 * agar tidak bisa di-bypass oleh klien yang memegang JWT valid.
 *
 * Pola meniru gate 2FA di JwtAuthenticationFilter (403 + marker "MFA_REQUIRED"):
 * di sini marker-nya "EMAIL_NOT_VERIFIED" agar frontend bisa membedakannya dari
 * penolakan RBAC biasa.
 *
 * Whitelist path diatur di WebConfig.excludePathPatterns — interceptor ini
 * default-deny untuk semua path yang tersisa.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class EmailVerifiedInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Preflight CORS selalu dibiarkan lewat.
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // Belum terautentikasi → biarkan lapisan JWT (filter/JwtInterceptor) yang
        // memutuskan 401; jangan double-handle di sini.
        if (!JwtContext.isAuthenticated()) {
            return true;
        }

        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            return true;
        }

        User user = userRepository.findById(userId).orElse(null);
        // SEMUA user wajib emailVerified=true untuk lolos — termasuk SuperAdmin & Google.
        // (User login Google di-set emailVerified=true saat login, jadi tetap lolos.)
        if (user != null && Boolean.TRUE.equals(user.getEmailVerified())) {
            return true;
        }

        log.warn("Akses ditolak (email belum diverifikasi) untuk user {} ke {}",
                JwtContext.getCurrentUserEmail(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"status\":false,\"message\":\"Email belum diverifikasi\",\"error\":\"EMAIL_NOT_VERIFIED\"}");
        return false;
    }
}
