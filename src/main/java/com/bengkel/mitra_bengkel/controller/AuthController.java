package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.auth.UserResponse;
import com.bengkel.mitra_bengkel.dto.auth.TenantOptionResponse;
import com.bengkel.mitra_bengkel.dto.auth.SelectTenantRequest;
import com.bengkel.mitra_bengkel.dto.auth.JwtResponse;
import com.bengkel.mitra_bengkel.dto.auth.LoginRequest;
import com.bengkel.mitra_bengkel.dto.auth.RegisterRequest;
import com.bengkel.mitra_bengkel.dto.auth.GoogleAuthRequest;
import com.bengkel.mitra_bengkel.dto.auth.ForgotPasswordRequest;
import com.bengkel.mitra_bengkel.dto.auth.ResetPasswordRequest;
import com.bengkel.mitra_bengkel.dto.auth.VerifyEmailRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.service.AuthService;
import com.bengkel.mitra_bengkel.service.EmailVerificationService;
import com.bengkel.mitra_bengkel.service.GoogleOAuthService;
import com.bengkel.mitra_bengkel.service.PasswordResetService;
import com.bengkel.mitra_bengkel.util.CookieUtil;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication API", description = "API untuk autentikasi dan manajemen user")
public class AuthController {

    private final AuthService authService;
    private final GoogleOAuthService googleOAuthService;
    private final PasswordResetService passwordResetService;
    private final EmailVerificationService emailVerificationService;
    private final CookieUtil cookieUtil;
    private final JwtUtil jwtUtil;
    private final com.bengkel.mitra_bengkel.service.TotpService totpService;
    private final com.bengkel.mitra_bengkel.service.EmailOtpService emailOtpService;

    @PostMapping("/login")
    @Operation(summary = "Login user", description = "Endpoint untuk login user dengan email dan password. Token diset di HttpOnly cookie.")
    public ResponseEntity<BaseResponse<Object>> login(
            @Parameter(description = "Data login", required = true) @Valid @RequestBody LoginRequest loginRequest,
            HttpServletResponse response) {
        String email = loginRequest.getEmail();
        String password = loginRequest.getPassword();

        log.info("Request login - email: {}", email);
        Map<String, Object> result = authService.login(email, password);

        String accessToken = (String) result.get("access_token");
        String refreshToken = (String) result.get("refresh_token");
        cookieUtil.addAuthCookies(response, accessToken, refreshToken);

        boolean requiresSelection = Boolean.TRUE.equals(result.get("requires_tenant_selection"));
        if (requiresSelection) {
            log.info("Response login: butuh pemilihan tenant (email={})", email);
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("requires_tenant_selection", true);
            body.put("perusahaan_options", result.get("perusahaan_options"));
            return ResponseEntity.ok(BaseResponse.success(
                    "Pilih perusahaan untuk melanjutkan", body));
        }

        UserResponse user = (UserResponse) result.get("data");
        log.info("Response login: berhasil (email={})", email);
        return ResponseEntity.ok(BaseResponse.success("Login berhasil", user));
    }

    @GetMapping("/my-perusahaan")
    @JwtRequired
    @Operation(summary = "Daftar perusahaan user", description = "Daftar perusahaan (membership aktif) milik user untuk pemilihan/switch tenant.")
    public ResponseEntity<BaseResponse<List<TenantOptionResponse>>> myPerusahaan() {
        String email = JwtContext.getCurrentUserEmail();
        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal mengambil daftar perusahaan", "User tidak terautentikasi"));
        }
        return ResponseEntity.ok(BaseResponse.success(
                "Berhasil mengambil daftar perusahaan", authService.getMyPerusahaan(email)));
    }

    @PostMapping("/select-tenant")
    @JwtRequired
    @Operation(summary = "Pilih / pindah perusahaan", description = "Memilih atau berpindah perusahaan aktif sesi. Token cookie diterbitkan ulang untuk tenant terpilih.")
    public ResponseEntity<BaseResponse<UserResponse>> selectTenant(
            @Valid @RequestBody SelectTenantRequest request,
            HttpServletResponse response) {
        String email = JwtContext.getCurrentUserEmail();
        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal memilih perusahaan", "User tidak terautentikasi"));
        }
        Map<String, Object> result = authService.selectTenant(email, request.getPerusahaanId());
        cookieUtil.addAuthCookies(response,
                (String) result.get("access_token"), (String) result.get("refresh_token"));
        return ResponseEntity.ok(BaseResponse.success(
                "Perusahaan aktif berhasil dipilih", (UserResponse) result.get("data")));
    }

    @PostMapping("/register")
    @Operation(summary = "Register user baru", description = "Endpoint untuk mendaftarkan user baru")
    public ResponseEntity<BaseResponse<UserResponse>> register(
            @Parameter(description = "Data registrasi", required = true) @Valid @RequestBody RegisterRequest registerRequest) {
        log.info("Request register - email: {}", registerRequest.getEmail());
        UserResponse userResponse = authService.register(registerRequest);

        log.info("Response register: berhasil (email={})", registerRequest.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Registrasi berhasil", userResponse));
    }

    @PostMapping("/google-auth")
    @Operation(summary = "Google OAuth Login", description = "Endpoint untuk login menggunakan Google OAuth dengan ID token. Token diset di HttpOnly cookie.")
    public ResponseEntity<BaseResponse<Object>> googleAuth(
            @Parameter(description = "Google ID token", required = true) @Valid @RequestBody GoogleAuthRequest googleRequest,
            HttpServletResponse response) {
        String idToken = googleRequest.getIdToken();
        log.info("Request googleAuth - login via Google ID token");
        JwtResponse jwtResponse = googleOAuthService.authenticateWithGoogle(idToken);

        cookieUtil.addAuthCookies(response, jwtResponse.getAccess_token(), jwtResponse.getRefresh_token());

        log.info("Response googleAuth: berhasil");
        return ResponseEntity.ok(BaseResponse.success("Google OAuth login berhasil", jwtResponse.getUser()));
    }

    @GetMapping("/me")
    @JwtRequired
    @Operation(summary = "Mengambil profil user yang sedang login",
               description = "Endpoint untuk mengambil data user yang sedang login berdasarkan JWT cookie. Dipakai untuk restore state di client saat page refresh.")
    public ResponseEntity<BaseResponse<UserResponse>> me() {
        String email = JwtContext.getCurrentUserEmail();
        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal mengambil profil", "User tidak terautentikasi"));
        }
        UserResponse userResponse = authService.getProfile(email);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil profil", userResponse));
    }

    @GetMapping("/ws-token")
    @JwtRequired
    @Operation(summary = "Token untuk handshake WebSocket",
               description = "Mengembalikan JWT (readable JS) untuk dipakai pada query param handshake Native WebSocket. " +
                       "Auth tetap via HttpOnly cookie; endpoint ini hanya menerbitkan token agar bisa dipakai di ?token=.")
    public ResponseEntity<BaseResponse<Map<String, String>>> wsToken() {
        String email = JwtContext.getCurrentUserEmail();
        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal menerbitkan token WebSocket", "User tidak terautentikasi"));
        }
        String token = jwtUtil.generateToken(
                email,
                JwtContext.getCurrentUserRole(),
                JwtContext.getCurrentUserId(),
                JwtContext.getCurrentPerusahaanId(),
                JwtContext.getCurrentCabangId(),
                JwtContext.getCurrentLoginAt());
        return ResponseEntity.ok(BaseResponse.success("Token WebSocket diterbitkan", Map.of("token", token)));
    }

    @PostMapping("/logout")
    @JwtRequired
    @Operation(summary = "Logout user", description = "Endpoint untuk logout user. Cookie token akan di-clear.")
    public ResponseEntity<BaseResponse<Map<String, String>>> logout(HttpServletResponse response) {
        String email = JwtContext.getCurrentUserEmail();
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request logout - email: {}, userId: {}", email, currentUserId);

        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal melakukan logout", "User tidak terautentikasi"));
        }

        Map<String, String> result = authService.logout(email);
        cookieUtil.clearAuthCookies(response);

        log.info("Response logout: berhasil");
        return ResponseEntity.ok(BaseResponse.success("Logout berhasil", result));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request reset password", description = "Selalu balas sukses untuk mencegah email enumeration. Jika email terdaftar, link reset dikirim ke inbox.")
    public ResponseEntity<BaseResponse<Map<String, String>>> forgotPassword(
            @Parameter(description = "Email user", required = true) @Valid @RequestBody ForgotPasswordRequest request) {
        log.info("Request forgotPassword - email: {}", request.getEmail());
        try {
            passwordResetService.requestReset(request.getEmail());
        } catch (BusinessException e) {
            // Rate-limit tetap dilempar agar client tahu (4xx).
            throw e;
        } catch (Exception e) {
            log.warn("Response forgotPassword: error diabaikan (ditelan): {}", e.getMessage(), e);
        }
        return ResponseEntity.ok(BaseResponse.success(
                "Jika email terdaftar, link reset password telah dikirim ke email Anda",
                Map.of("ok", "true")));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password dengan token", description = "Token dari link email. Token sekali pakai dan berlaku 1 jam.")
    public ResponseEntity<BaseResponse<Map<String, String>>> resetPassword(
            @Parameter(description = "Data reset password", required = true) @Valid @RequestBody ResetPasswordRequest request) {
        log.info("Request resetPassword - reset via token");
        passwordResetService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(BaseResponse.success(
                "Password berhasil diubah. Silakan login dengan password baru.",
                Map.of("ok", "true")));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verifikasi email dengan token", description = "Token dari link email. Token sekali pakai. Menandai email_verified=true.")
    public ResponseEntity<BaseResponse<Map<String, String>>> verifyEmail(
            @Parameter(description = "Data verifikasi email", required = true) @Valid @RequestBody VerifyEmailRequest request) {
        log.info("Request verifyEmail - verifikasi via token");
        emailVerificationService.verifyEmail(request.getToken());
        return ResponseEntity.ok(BaseResponse.success(
                "Email berhasil diverifikasi.",
                Map.of("ok", "true")));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token", description = "Endpoint untuk refresh access token. Refresh token dibaca dari cookie REFRESH_TOKEN.")
    public ResponseEntity<BaseResponse<Map<String, Object>>> refreshToken(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = cookieUtil.extractCookie(request, CookieUtil.REFRESH_TOKEN_COOKIE);

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException("Refresh token tidak ditemukan");
        }

        log.info("Request refreshToken - refresh access token");
        Map<String, Object> result;
        try {
            result = authService.refreshToken(refreshToken);
        } catch (com.bengkel.mitra_bengkel.exception.SessionExpiredException e) {
            log.warn("Refresh ditolak - sesi melebihi batas absolut");
            cookieUtil.clearAuthCookies(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Sesi telah berakhir, silakan login kembali", e.getMessage()));
        }

        String newAccessToken = (String) result.get("access_token");
        String newRefreshToken = (String) result.get("refresh_token");
        cookieUtil.addAuthCookies(response, newAccessToken, newRefreshToken);

        log.info("Response refreshToken: token berhasil di-refresh");

        Map<String, Object> body = Map.of("message", "Token berhasil di-refresh");
        return ResponseEntity.ok(BaseResponse.success("Token berhasil di-refresh", body));
    }

    // ===== 2FA Google Authenticator (TOTP) — semua role =====

    @PostMapping("/totp/setup")
    @JwtRequired
    @Operation(summary = "Mulai enrollment 2FA", description = "Generate secret + QR untuk discan Google Authenticator. Belum mengaktifkan 2FA.")
    public ResponseEntity<BaseResponse<com.bengkel.mitra_bengkel.dto.auth.TotpSetupResponse>> totpSetup() {
        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal memulai 2FA", "User tidak terautentikasi"));
        }
        return ResponseEntity.ok(BaseResponse.success(
                "Scan QR berikut dengan Google Authenticator", totpService.setup(userId)));
    }

    @PostMapping("/totp/activate")
    @JwtRequired
    @Operation(summary = "Aktifkan 2FA", description = "Verifikasi kode pertama dari authenticator lalu aktifkan 2FA.")
    public ResponseEntity<BaseResponse<Map<String, String>>> totpActivate(
            @Valid @RequestBody com.bengkel.mitra_bengkel.dto.auth.TotpCodeRequest request) {
        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal mengaktifkan 2FA", "User tidak terautentikasi"));
        }
        totpService.activate(userId, request.getCode());
        return ResponseEntity.ok(BaseResponse.success("2FA berhasil diaktifkan", Map.of("ok", "true")));
    }

    @PostMapping("/totp/disable")
    @JwtRequired
    @Operation(summary = "Nonaktifkan 2FA", description = "Verifikasi kode lalu nonaktifkan 2FA dan hapus secret.")
    public ResponseEntity<BaseResponse<Map<String, String>>> totpDisable(
            @Valid @RequestBody com.bengkel.mitra_bengkel.dto.auth.TotpCodeRequest request) {
        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal menonaktifkan 2FA", "User tidak terautentikasi"));
        }
        totpService.disable(userId, request.getCode());
        return ResponseEntity.ok(BaseResponse.success("2FA berhasil dinonaktifkan", Map.of("ok", "true")));
    }

    @PostMapping("/totp/verify")
    @JwtRequired
    @Operation(summary = "Verifikasi gate 2FA saat login", description = "Validasi kode lalu terbitkan ulang token sesi (mfa=true).")
    public ResponseEntity<BaseResponse<UserResponse>> totpVerify(
            @Valid @RequestBody com.bengkel.mitra_bengkel.dto.auth.TotpCodeRequest request,
            HttpServletResponse response) {
        Long userId = JwtContext.getCurrentUserId();
        String email = JwtContext.getCurrentUserEmail();
        if (userId == null || email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal verifikasi 2FA", "User tidak terautentikasi"));
        }
        totpService.verifyLogin(userId, request.getCode());
        Map<String, Object> result = authService.markMfaVerified(email);
        cookieUtil.addAuthCookies(response,
                (String) result.get("access_token"), (String) result.get("refresh_token"));
        return ResponseEntity.ok(BaseResponse.success(
                "Verifikasi 2FA berhasil", (UserResponse) result.get("data")));
    }

    @PostMapping("/totp/reset/request")
    @JwtRequired
    @Operation(summary = "Minta reset 2FA via email", description = "Kirim link ke email user untuk menonaktifkan 2FA (mis. HP authenticator hilang).")
    public ResponseEntity<BaseResponse<Map<String, String>>> totpResetRequest() {
        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal memproses reset 2FA", "User tidak terautentikasi"));
        }
        totpService.requestReset(userId);
        return ResponseEntity.ok(BaseResponse.success(
                "Jika 2FA aktif, link reset telah dikirim ke email Anda", Map.of("ok", "true")));
    }

    @PostMapping("/totp/reset/confirm")
    @Operation(summary = "Konfirmasi reset 2FA", description = "Token dari link email. Menonaktifkan 2FA & menghapus secret.")
    public ResponseEntity<BaseResponse<Map<String, String>>> totpResetConfirm(
            @Valid @RequestBody VerifyEmailRequest request) {
        totpService.confirmReset(request.getToken());
        return ResponseEntity.ok(BaseResponse.success(
                "2FA berhasil dinonaktifkan. Silakan login kembali.", Map.of("ok", "true")));
    }

    // ===== Verifikasi email via kode OTP (setelah login) =====

    @PostMapping("/email-otp/send")
    @JwtRequired
    @Operation(summary = "Kirim kode OTP verifikasi email",
               description = "Kirim / kirim ulang kode 6 digit ke email user yang sedang login.")
    public ResponseEntity<BaseResponse<Map<String, String>>> sendEmailOtp() {
        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal mengirim kode", "User tidak terautentikasi"));
        }
        emailOtpService.sendOtp(userId);
        return ResponseEntity.ok(BaseResponse.success(
                "Kode verifikasi telah dikirim ke email Anda", Map.of("ok", "true")));
    }

    @PostMapping("/email-otp/verify")
    @JwtRequired
    @Operation(summary = "Verifikasi kode OTP email",
               description = "Validasi kode 6 digit dari email lalu tandai email terverifikasi.")
    public ResponseEntity<BaseResponse<UserResponse>> verifyEmailOtp(
            @Valid @RequestBody com.bengkel.mitra_bengkel.dto.auth.TotpCodeRequest request) {
        Long userId = JwtContext.getCurrentUserId();
        String email = JwtContext.getCurrentUserEmail();
        if (userId == null || email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Gagal verifikasi email", "User tidak terautentikasi"));
        }
        emailOtpService.verifyOtp(userId, request.getCode());
        UserResponse userResponse = authService.getProfile(email);
        return ResponseEntity.ok(BaseResponse.success("Email berhasil diverifikasi", userResponse));
    }
}
