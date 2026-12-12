package com.bengkel.mitra_bengkel.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;
    private final SuperAdminTenantInterceptor superAdminTenantInterceptor;
    private final EmailVerifiedInterceptor emailVerifiedInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/refresh",
                        "/api/auth/google-auth",
                        "/api/perusahaan/logo/**",
                        "/public/**",
                        "/api-docs/**",
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/swagger-ui.html"
                );

        // Didaftarkan setelah JwtInterceptor agar SecurityContext sudah terisi
        // sehingga JwtContext.hasRole("SuperAdmin") bisa dibaca dengan benar
        registry.addInterceptor(superAdminTenantInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/refresh",
                        "/api/auth/google-auth",
                        "/api/perusahaan/logo/**",
                        "/public/**",
                        "/api-docs/**",
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/swagger-ui.html"
                );

        // Gate verifikasi email: blokir semua endpoint bisnis sampai email
        // terverifikasi. Whitelist = path publik/bootstrap + endpoint yang harus
        // tetap bisa diakses user yang belum verifikasi (kirim/verify OTP, /me,
        // logout, self-service auth). Didaftarkan setelah JwtInterceptor agar
        // SecurityContext (userId/role) sudah terisi.
        registry.addInterceptor(emailVerifiedInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/refresh",
                        "/api/auth/google-auth",
                        "/api/perusahaan/logo/**",
                        "/public/**",
                        "/api-docs/**",
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/swagger-ui.html",
                        // Endpoint yang wajib tetap terjangkau saat email belum diverifikasi
                        "/api/auth/email-otp/send",
                        "/api/auth/email-otp/verify",
                        "/api/auth/me",
                        "/api/auth/logout",
                        "/api/auth/verify-email",
                        "/api/auth/my-perusahaan",
                        "/api/auth/select-tenant",
                        "/api/auth/forgot-password",
                        "/api/auth/reset-password"
                );
    }
}
