package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.auth.JwtResponse;
import com.bengkel.mitra_bengkel.dto.auth.UserResponse;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.entity.UserPerusahaan;
import com.bengkel.mitra_bengkel.repository.UserPerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import com.bengkel.mitra_bengkel.repository.RolePermissionRepository;
import com.bengkel.mitra_bengkel.util.JwtUtil;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleOAuthService {

    private final UserRepository userRepository;
    private final UserPerusahaanRepository userPerusahaanRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final JwtUtil jwtUtil;
    private final AuthService authService;

    @Value("${google.oauth.client-id}")
    private String googleClientId;

    /**
     * Verifikasi Google ID Token dan login/register user
     */
    @Transactional
    public JwtResponse authenticateWithGoogle(String idTokenString) {
        log.info("Memverifikasi Google ID Token");

        // Verifikasi Google ID Token
        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(),
                GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(googleClientId))
                .build();

        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(idTokenString);
        } catch (Exception e) {
            log.error("Error saat verifikasi Google token: {}", e.getMessage());
            throw new BusinessException("Gagal memverifikasi Google token: " + e.getMessage());
        }

        if (idToken != null) {
            log.info("Google response : " + idToken.getPayload());
            GoogleIdToken.Payload payload = idToken.getPayload();

            String email = payload.getEmail();
            String googleId = payload.getSubject();
            String name = (String) payload.get("name");
            String picture = (String) payload.get("picture");
            Boolean emailVerified = payload.getEmailVerified();

            log.info("Google token valid untuk email: {}", email);

            if (!emailVerified) {
                throw new BusinessException("Email Google belum terverifikasi");
            }

            // Cari user berdasarkan email atau googleId
            Optional<User> existingUser = userRepository.findByEmailOrGoogleId(email, googleId);
            User user;

            if (existingUser.isPresent()) {
                // User sudah ada, update informasi Google
                user = existingUser.get();
                user.setGoogleId(googleId);
                user.setProfilePicture(picture);
                user.setEmailVerified(emailVerified);
                if (user.getNama() == null || user.getNama().isEmpty()) {
                    user.setNama(name);
                }
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);
                log.info("User existing diupdate dengan info Google: {}", email);
            } else {
                log.warn("Google login gagal - email belum terdaftar: {}", email);
                throw new BusinessException(
                        "Anda belum melakukan registrasi. Silahkan registrasi terlebih dahulu.");
            }

            // Resolusi membership aktif. Bila >1, terbitkan token tanpa perusahaan;
            // frontend lanjut memanggil /select-tenant (multi-aktif).
            List<UserPerusahaan> memberships = userPerusahaanRepository.findByUserIdAndStatus(user.getId(), "1");
            if (memberships.isEmpty()) {
                throw new BusinessException("Akun belum terhubung ke perusahaan aktif. Hubungi admin.");
            }
            UserPerusahaan membership = memberships.size() == 1 ? memberships.get(0) : null;

            if (membership != null) {
                authService.assertLoginAllowed(membership);
            }

            Long perusahaanId = membership != null && membership.getPerusahaan() != null
                    ? membership.getPerusahaan().getId() : null;
            Long cabangId = membership != null && membership.getCabang() != null
                    ? membership.getCabang().getId() : null;
            String role = membership != null && membership.getRole() != null
                    ? membership.getRole().getName() : null;
            // Gate 2FA juga berlaku untuk login Google: user ber-TOTP (role apa pun) mulai mfa=false.
            boolean mfa = !Boolean.TRUE.equals(user.getTotpEnabled());
            // Login baru = mulai sesi baru, jadi loginAt = sekarang (dasar batas absolut umur sesi).
            long loginAt = System.currentTimeMillis();
            String accessToken = jwtUtil.generateToken(user.getEmail(), role, user.getId(), perusahaanId, cabangId,
                    mfa, loginAt);
            String refreshToken = jwtUtil.generateRefreshToken(user.getEmail(), user.getId(), perusahaanId, cabangId,
                    mfa, loginAt);

            return JwtResponse.builder()
                    .access_token(accessToken)
                    .refresh_token(refreshToken)
                    .token_type("Bearer")
                    .expires_in(86400L) // 24 hours in seconds
                    .user(convertToUserResponse(user, membership, mfa))
                    .build();
        } else {
            throw new BusinessException("Google ID Token tidak valid");
        }
    }

    /**
     * Convert User entity to UserResponse DTO
     */
    public UserResponse convertToUserResponse(User user, UserPerusahaan membership) {
        return convertToUserResponse(user, membership, true);
    }

    public UserResponse convertToUserResponse(User user, UserPerusahaan membership, boolean mfaVerified) {
        var role = membership != null ? membership.getRole() : null;
        Perusahaan perusahaan = membership != null ? membership.getPerusahaan() : null;
        var cabang = membership != null ? membership.getCabang() : null;

        List<String> permissions = role != null
                ? rolePermissionRepository.findPermissionCodesByRoleId(role.getId())
                : List.of();
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .nama(user.getNama())
                .noTelepon(user.getNoTelepon())
                .alamat(user.getAlamat())
                .role(role != null ? role.getId().toString() : "1")
                .roleNama(role != null ? role.getName() : "kasir")
                .googleId(user.getGoogleId())
                .profilePicture(user.getProfilePicture())
                .emailVerified(user.getEmailVerified())
                .perusahaanId(perusahaan != null ? perusahaan.getId() : null)
                .namaPerusahaan(perusahaan != null ? perusahaan.getNamaPerusahaan() : null)
                .cabangId(cabang != null ? cabang.getId() : null)
                .namaCabang(cabang != null ? cabang.getNamaCabang() : null)
                .statusPlatform(perusahaan != null ? perusahaan.getStatusPlatform() : null)
                .platformExpiredAt(perusahaan != null ? perusahaan.getPlatformExpiredAt() : null)
                .platformGraceUntil(perusahaan != null ? perusahaan.getPlatformGraceUntil() : null)
                .trialEndedAt(perusahaan != null ? perusahaan.getTrialEndedAt() : null)
                .platformLimitedUntil(perusahaan != null ? perusahaan.getPlatformLimitedUntil() : null)
                .platformSuspendedUntil(perusahaan != null ? perusahaan.getPlatformSuspendedUntil() : null)
                .terminatedAt(perusahaan != null ? perusahaan.getTerminatedAt() : null)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .permissions(permissions)
                .totpEnabled(Boolean.TRUE.equals(user.getTotpEnabled()))
                .mfaVerified(mfaVerified)
                .build();
    }
}