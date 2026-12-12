package com.bengkel.mitra_bengkel.config;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.service.PermissionCacheService;
import com.bengkel.mitra_bengkel.service.RateLimitService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import java.util.Set;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@Slf4j
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final PermissionCacheService permissionCacheService;
    private final RateLimitService rateLimitService;

    // HTTP method yang mengubah data — dikenai rate limit tulis per-user.
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    // false = dry-run: pelanggaran permission hanya di-log WARN. Prod wajib true.
    @Value("${app.rbac.enforce:false}")
    private boolean rbacEnforce;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // log.info("JwtInterceptor - Request URI: {}, Handler: {}", request.getRequestURI(), handler.getClass().getSimpleName());

        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;

            // Check if method has @JwtRequired annotations
            JwtRequired jwtRequired = handlerMethod.getMethodAnnotation(JwtRequired.class);
            if (jwtRequired != null) {
                // Check if user is authenticated
                if (!JwtContext.isAuthenticated()) {
                    log.warn("JwtInterceptor - Unauthorized access attempt to protected endpoint: {}", request.getRequestURI());
                    log.info("JwtInterceptor - Authentication in SecurityContext: {}",
                        org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"status\":false,\"message\":\"JWT token required\",\"error\":\"Unauthorized\"}");
                    return false;
                }

                // Rate limit tulis per-user: cegah bot/script menyalahgunakan token sah
                // untuk input/manipulasi data massal. Ditaruh sebelum RBAC agar burst ditolak
                // murah & tetap aktif walau RBAC masih dry-run. GET tidak dibatasi.
                if (WRITE_METHODS.contains(request.getMethod())) {
                    Long userId = JwtContext.getCurrentUserId();
                    if (userId != null && !rateLimitService.tryConsumeWrite(userId)) {
                        log.warn("JwtInterceptor - Write rate limit exceeded for user {} on URI: {}",
                                JwtContext.getCurrentUserEmail(), request.getRequestURI());
                        response.setStatus(429);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"status\":false,\"message\":\"Terlalu banyak permintaan. Coba lagi dalam beberapa saat.\",\"error\":\"Too Many Requests\"}");
                        return false;
                    }
                }

                // Check roles if specified
                String[] requiredRoles = jwtRequired.roles();
                if (requiredRoles.length > 0) {
                    boolean hasRequiredRole = false;
                    for (String role : requiredRoles) {
                        if (JwtContext.hasRole(role)) {
                            hasRequiredRole = true;
                            break;
                        }
                    }
                    if (!hasRequiredRole) {
                        log.warn("JwtInterceptor - Insufficient permissions for user {} to access endpoint: {}",
                                JwtContext.getCurrentUserEmail(), request.getRequestURI());
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"status\":false,\"message\":\"Insufficient permissions\",\"error\":\"Forbidden\"}");
                        return false;
                    }
                }

                // Check permission codes if specified (RBAC). SuperAdmin bypass —
                // konsisten dengan hasPermission di frontend AuthContext.
                String[] requiredPermissions = jwtRequired.permissions();
                if (requiredPermissions.length > 0 && !JwtContext.hasRole("SuperAdmin")) {
                    String roleName = JwtContext.getCurrentUserRole();
                    Long perusahaanId = JwtContext.getCurrentPerusahaanId();
                    if (!permissionCacheService.hasAnyPermission(roleName, perusahaanId, requiredPermissions)) {
                        if (rbacEnforce) {
                            log.warn("JwtInterceptor - RBAC denied: user {} (role {}) lacks {} for URI {}",
                                    JwtContext.getCurrentUserEmail(), roleName,
                                    String.join("|", requiredPermissions), request.getRequestURI());
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"status\":false,\"message\":\"Insufficient permissions\",\"error\":\"Forbidden\"}");
                            return false;
                        }
                        log.warn("RBAC dry-run: user {} (role {}) lacks {} for URI {}",
                                JwtContext.getCurrentUserEmail(), roleName,
                                String.join("|", requiredPermissions), request.getRequestURI());
                    }
                }
            } else {
                log.info("JwtInterceptor - No @JwtRequired annotation found for endpoint: {}", request.getRequestURI());
            }
        }

        return true;
    }
}
