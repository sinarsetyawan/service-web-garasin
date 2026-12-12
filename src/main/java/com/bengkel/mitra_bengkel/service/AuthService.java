package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.PlatformStatus;
import com.bengkel.mitra_bengkel.dto.auth.TenantOptionResponse;
import com.bengkel.mitra_bengkel.dto.auth.UserResponse;
import com.bengkel.mitra_bengkel.dto.auth.RegisterRequest;
import com.bengkel.mitra_bengkel.dto.auth.UpdateProfileRequest;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.entity.UserPerusahaan;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import com.bengkel.mitra_bengkel.repository.RolePermissionRepository;
import com.bengkel.mitra_bengkel.repository.UserPerusahaanRepository;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.exception.SessionExpiredException;
import com.bengkel.mitra_bengkel.util.JwtUtil;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final UserPerusahaanRepository userPerusahaanRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;
    private final RateLimitService rateLimitService;
    private final PerusahaanRepository perusahaanRepository;
    private final PlatformLifecycleService platformLifecycleService;
    private final PermissionCacheService permissionCacheService;

    /**
     * Login user dengan email dan password.
     *
     * Karena satu user bisa aktif di banyak perusahaan, hasil login bisa berupa:
     * - tepat 1 membership aktif: langsung terbitkan token untuk perusahaan itu.
     * - >1 membership aktif: kembalikan daftar perusahaan + token "belum pilih tenant";
     *   client wajib memanggil /select-tenant.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> login(String email, String password) {
        log.info("Proses login untuk email: {}", email);

        // Rate limit per-username (sebelum cek password apapun)
        rateLimitService.checkLoginRate(email);

        // Cek apakah email sedang diblokir karena terlalu banyak percobaan
        long blockedSeconds = loginAttemptService.getBlockedSeconds(email);
        if (blockedSeconds > 0) {
            throw new BusinessException(loginAttemptService.getErrorMessage(blockedSeconds));
        }

        if (!isValidCredentials(email, password)) {
            loginAttemptService.loginFailed(email);
            throw new BusinessException("Email atau password salah");
        }

        User userEntity = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        List<UserPerusahaan> memberships = userPerusahaanRepository
                .findByUserIdAndStatus(userEntity.getId(), "1");
        if (memberships.isEmpty()) {
            throw new BusinessException("Akun belum terhubung ke perusahaan aktif. Hubungi admin.");
        }

        // Reset counter percobaan login jika berhasil
        loginAttemptService.loginSucceeded(email);

        // Login baru = mulai sesi baru. loginAt ini dipertahankan (tidak di-reset) di
        // setiap penerbitan ulang token berikutnya (refresh, select-tenant, mfa verify),
        // menjadi dasar batas absolut umur sesi.
        long loginAt = System.currentTimeMillis();

        Map<String, Object> response = new HashMap<>();
        response.put("token_type", "Bearer");
        response.put("expires_in", 3600);
        response.put("refresh_token", generateRefreshToken(email, userEntity.getId(), null, null, loginAt));

        // Membership global (perusahaan null), mis. SuperAdmin pemilik aplikasi:
        // tidak terikat tenant, langsung terbitkan token tanpa pemilihan perusahaan.
        Optional<UserPerusahaan> globalMembership = memberships.stream()
                .filter(m -> m.getPerusahaan() == null)
                .findFirst();
        if (globalMembership.isPresent()) {
            UserPerusahaan membership = globalMembership.get();
            boolean mfa = isMfaSatisfied(userEntity);
            response.put("requires_tenant_selection", false);
            response.put("access_token", generateTokenForMembership(userEntity, membership, loginAt));
            // SuperAdmin ber-2FA: refresh token juga mfa=false agar refresh tetap ter-gate.
            response.put("refresh_token", generateRefreshToken(email, userEntity.getId(), null, null, mfa, loginAt));
            response.put("data", buildUserResponse(userEntity, membership, mfa));
            return response;
        }

        if (memberships.size() == 1) {
            UserPerusahaan membership = memberships.get(0);
            assertLoginAllowed(membership);
            boolean mfa = isMfaSatisfied(userEntity);
            response.put("requires_tenant_selection", false);
            response.put("access_token", generateTokenForMembership(userEntity, membership, loginAt));
            // User ber-2FA: refresh token juga mfa=false agar refresh tetap ter-gate.
            response.put("refresh_token", generateRefreshToken(email, userEntity.getId(), null, null, mfa, loginAt));
            response.put("data", buildUserResponse(userEntity, membership, mfa));
        } else {
            // Belum bisa menentukan tenant: terbitkan token tanpa perusahaan, minta user memilih.
            response.put("requires_tenant_selection", true);
            response.put("access_token", generateToken(email, null, userEntity.getId(), null, null, loginAt));
            response.put("perusahaan_options", toTenantOptions(memberships));
            response.put("data", null);
        }
        return response;
    }

    /**
     * Daftar perusahaan (membership aktif) milik user, untuk pemilihan/switch tenant di UI.
     */
    @Transactional(readOnly = true)
    public List<TenantOptionResponse> getMyPerusahaan(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        return toTenantOptions(userPerusahaanRepository.findByUserIdAndStatus(user.getId(), "1"));
    }

    /**
     * Memilih / berpindah tenant tanpa logout. Menerbitkan ulang token untuk perusahaan terpilih.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> selectTenant(String email, Long perusahaanId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        UserPerusahaan membership = userPerusahaanRepository
                .findByUserIdAndPerusahaanIdAndStatus(user.getId(), perusahaanId, "1")
                .orElseThrow(() -> new BusinessException(
                        "Anda tidak memiliki keanggotaan aktif pada perusahaan tersebut"));

        assertLoginAllowed(membership);

        // Pertahankan loginAt sesi berjalan (bukan reset) — select-tenant tidak boleh
        // diam-diam memperpanjang umur sesi melewati batas absolut.
        Long loginAt = JwtContext.getCurrentLoginAt();
        if (loginAt == null) {
            loginAt = System.currentTimeMillis(); // access token pre-migrasi tanpa klaim loginAt
        }

        Map<String, Object> response = new HashMap<>();
        Long selectedPerusahaanId = membership.getPerusahaan() != null ? membership.getPerusahaan().getId() : null;
        Long selectedCabangId = membership.getCabang() != null ? membership.getCabang().getId() : null;
        boolean mfa = isMfaSatisfied(user);
        response.put("token_type", "Bearer");
        response.put("expires_in", 3600);
        response.put("access_token", generateTokenForMembership(user, membership, loginAt));
        response.put("refresh_token",
                generateRefreshToken(email, user.getId(), selectedPerusahaanId, selectedCabangId, mfa, loginAt));
        response.put("data", buildUserResponse(user, membership, mfa));
        return response;
    }

    /**
     * Gating login berdasarkan status langganan platform perusahaan.
     */
    public void assertLoginAllowed(UserPerusahaan membership) {
        if (membership == null || membership.getPerusahaan() == null) {
            return;
        }
        String status = membership.getPerusahaan().getStatusPlatform();
        if (status == null || PlatformStatus.isLoginAllowedForAll(status)) {
            return;
        }
        if (PlatformStatus.isBlocked(status)) {
            throw new BusinessException("Akun perusahaan telah dihentikan. Hubungi admin.");
        }
        if (PlatformStatus.isOwnerOnly(status)) {
            String roleName = membership.getRole() != null ? membership.getRole().getName() : null;
            if (!"Owner".equals(roleName)) {
                throw new BusinessException(
                        "Langganan perusahaan tidak aktif. Hanya Owner yang dapat masuk untuk melunasi tagihan.");
            }
        }
    }

    /**
     * Register user baru — otomatis buat Perusahaan dan membership Owner aktif.
     */
    @Transactional
    public UserResponse register(RegisterRequest registerRequest) {
        String email = registerRequest.getEmail();
        String password = registerRequest.getPassword();
        String nama = registerRequest.getNama();
        String namaBengkel = registerRequest.getNamaBengkel();
        String noTelepon = registerRequest.getNoTelepon();
        String alamat = registerRequest.getAlamat();

        log.info("Proses registrasi untuk email: {}", email);

        if (isEmailExists(email)) {
            throw new BusinessException("Email sudah terdaftar");
        }

        com.bengkel.mitra_bengkel.util.PasswordPolicy.validate(password);

        String hashedPassword = passwordEncoder.encode(password);

        Role userRole = roleRepository.findByName("Owner")
                .orElseThrow(() -> new BusinessException("Role default 'Owner' tidak ditemukan"));

        // Buat Perusahaan baru dengan status TRIAL + jadwal siklus langganan
        LocalDateTime now = LocalDateTime.now();
        Perusahaan perusahaan = Perusahaan.builder()
                .namaPerusahaan(namaBengkel)
                .emailOwner(email)
                .telepon(noTelepon)
                .alamat(alamat)
                .onboardingCompleted(false)
                .build();
        platformLifecycleService.applyTrialSchedule(perusahaan, now);
        Perusahaan savedPerusahaan = perusahaanRepository.save(perusahaan);

        // Buat identitas user
        User user = User.builder()
                .email(email)
                .nama(nama)
                .password(hashedPassword)
                .noTelepon(noTelepon)
                .alamat(alamat)
                .build();
        User savedUser = userRepository.save(user);

        // Buat membership Owner aktif (cabang menyusul saat onboarding)
        UserPerusahaan membership = UserPerusahaan.builder()
                .user(savedUser)
                .perusahaan(savedPerusahaan)
                .role(userRole)
                .status("1")
                .build();
        userPerusahaanRepository.save(membership);

        log.info("Registrasi selesai: userId={}, perusahaanId={}",
                savedUser.getId(), savedPerusahaan.getId());

        // Email verifikasi TIDAK dikirim otomatis saat registrasi.
        // Link aktivasi dikirim manual setelah user login, dari halaman onboarding
        // (tombol "Kirim Link Aktivasi" -> POST /onboarding/resend-verification).
        // User dibuat dengan emailVerified=false.

        return UserResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getEmail())
                .nama(savedUser.getNama())
                .role(userRole.getName())
                .emailVerified(savedUser.getEmailVerified())
                .perusahaanId(savedPerusahaan.getId())
                .namaPerusahaan(savedPerusahaan.getNamaPerusahaan())
                .onboardingCompleted(savedPerusahaan.getOnboardingCompleted())
                .statusPlatform(savedPerusahaan.getStatusPlatform())
                .createdAt(savedUser.getCreatedAt())
                .updatedAt(savedUser.getUpdatedAt())
                .build();
    }

    /**
     * Mengambil profil user yang sedang login pada tenant terpilih (dari JWT).
     */
    @Transactional(readOnly = true)
    public UserResponse getProfile(String email) {
        log.info("Mengambil profil user untuk email: {}", email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        UserPerusahaan membership = resolveSelectedMembership(user);
        return buildUserResponse(user, membership);
    }

    /**
     * Update profil user + data perusahaan/cabang pada tenant terpilih.
     */
    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest updateRequest) {
        log.info("Request update profile : {}", updateRequest.toString());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        UserPerusahaan membership = resolveSelectedMembership(user);
        Perusahaan perusahaan = membership != null ? membership.getPerusahaan() : null;
        Cabang cabang = membership != null ? membership.getCabang() : null;

        if (updateRequest.getNama() != null) {
            user.setNama(updateRequest.getNama());
        }
        if (updateRequest.getNoTelepon() != null) {
            user.setNoTelepon(updateRequest.getNoTelepon());
        }
        if (updateRequest.getAlamat() != null) {
            user.setAlamat(updateRequest.getAlamat());
        }
        if (updateRequest.getNamaPerusahaan() != null && perusahaan != null) {
            perusahaan.setNamaPerusahaan(updateRequest.getNamaPerusahaan());
        }
        if (updateRequest.getNamaCabang() != null && cabang != null) {
            cabang.setNamaCabang(updateRequest.getNamaCabang());
        }
        if (updateRequest.getAlamatCabang() != null && cabang != null) {
            cabang.setAlamat(updateRequest.getAlamatCabang());
        }
        if (updateRequest.getAlamatPerusahaan() != null && perusahaan != null) {
            perusahaan.setAlamat(updateRequest.getAlamatPerusahaan());
        }

        if (perusahaan != null) {
            perusahaanRepository.save(perusahaan);
        }
        userRepository.save(user);

        return buildUserResponse(user, membership);
    }

    /**
     * Logout user (synchronous)
     */
    public Map<String, String> logout(String email) {
        log.info("Proses logout user untuk email: {}", email);

        String token = JwtContext.getCurrentUserToken();
        if (token != null) {
            jwtUtil.blacklistToken(token);
            log.info("Token untuk email {} berhasil di-blacklist", email);
        }

        Map<String, String> response = new HashMap<>();
        response.put("message", "Logout berhasil");
        return response;
    }

    /**
     * Refresh access token — mempertahankan tenant terpilih dari refresh flow.
     */
    public Map<String, Object> refreshToken(String refreshToken) {
        log.info("Proses refresh token");

        if (!jwtUtil.validateToken(refreshToken) || !jwtUtil.isRefreshToken(refreshToken)) {
            throw new BusinessException("Refresh token tidak valid");
        }

        String email = jwtUtil.extractEmail(refreshToken);
        Long userId = jwtUtil.extractUserId(refreshToken);
        log.info("Refresh token extracted - email: {}, userId: {}", email, userId);

        if (email == null) {
            throw new BusinessException("Refresh token tidak memiliki email");
        }

        Long loginAt = jwtUtil.extractLoginAt(refreshToken);
        if (loginAt == null) {
            // Migrasi: refresh token lama belum punya klaim loginAt — anggap baru login
            // sekarang supaya sesi aktif tidak mendadak putus saat fitur ini dirilis.
            loginAt = System.currentTimeMillis();
            log.info("Refresh token tanpa klaim loginAt (pre-migrasi) - treat sebagai login baru: email={}", email);
        } else if (jwtUtil.isAbsoluteSessionExpired(loginAt)) {
            log.info("Refresh ditolak - sesi melebihi batas absolut ({} ms) untuk email={}",
                    jwtUtil.getAbsoluteSessionExpiration(), email);
            throw new SessionExpiredException("Sesi Anda telah berakhir. Silakan login kembali.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan untuk email: " + email));
        Long effectiveUserId = (userId != null) ? userId : user.getId();

        // Endpoint refresh di-skip dari JwtAuthenticationFilter (pakai refresh-token
        // cookie, bukan access-token), sehingga SecurityContext/JwtContext kosong di
        // sini. Tenant terpilih HARUS dibaca dari klaim refresh token itu sendiri,
        // bukan dari JwtContext.getCurrentPerusahaanId() (selalu null saat refresh),
        // supaya user dengan >1 membership aktif tidak kehilangan tenant setelah refresh.
        Long perusahaanIdFromToken = jwtUtil.extractPerusahaanId(refreshToken);
        UserPerusahaan membership = resolveSelectedMembership(user, perusahaanIdFromToken);
        if (membership == null) {
            List<UserPerusahaan> memberships = userPerusahaanRepository.findByUserIdAndStatus(user.getId(), "1");
            if (memberships.size() == 1) {
                membership = memberships.get(0);
            }
        }

        Long perusahaanId = membership != null && membership.getPerusahaan() != null
                ? membership.getPerusahaan().getId() : null;
        Long cabangId = membership != null && membership.getCabang() != null
                ? membership.getCabang().getId() : null;
        String role = membership != null && membership.getRole() != null
                ? membership.getRole().getName() : null;

        // Pertahankan status verifikasi 2FA dari refresh token lama agar refresh
        // tidak mereset gate (sesi terverifikasi tetap terverifikasi; yang ter-gate tetap).
        boolean mfa = jwtUtil.extractMfa(refreshToken);

        Map<String, Object> response = new HashMap<>();
        response.put("access_token",
                jwtUtil.generateToken(email, role, effectiveUserId, perusahaanId, cabangId, mfa, loginAt));
        response.put("refresh_token",
                jwtUtil.generateRefreshToken(email, effectiveUserId, perusahaanId, cabangId, mfa, loginAt));
        response.put("token_type", "Bearer");
        response.put("expires_in", 3600);
        return response;
    }

    private boolean isValidCredentials(String email, String password) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            return passwordEncoder.matches(password, user.getPassword());
        }
        log.warn("User not found for email: {}", email);
        return false;
    }

    private boolean isEmailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    private String generateToken(String email, String role, Long userId, Long perusahaanId, Long cabangId,
            Long loginAt) {
        return jwtUtil.generateToken(email, role, userId, perusahaanId, cabangId, loginAt);
    }

    private String generateTokenForMembership(User user, UserPerusahaan membership, Long loginAt) {
        Long perusahaanId = membership.getPerusahaan() != null ? membership.getPerusahaan().getId() : null;
        Long cabangId = membership.getCabang() != null ? membership.getCabang().getId() : null;
        String role = membership.getRole() != null ? membership.getRole().getName() : null;
        return jwtUtil.generateToken(user.getEmail(), role, user.getId(), perusahaanId, cabangId,
                isMfaSatisfied(user), loginAt);
    }

    /**
     * mfa=true berarti sesi tidak perlu (atau sudah lolos) gate 2FA.
     * Gate berlaku untuk semua user (role apa pun) yang mengaktifkan TOTP.
     */
    private boolean isMfaSatisfied(User user) {
        return !Boolean.TRUE.equals(user.getTotpEnabled());
    }

    private String generateRefreshToken(String email, Long userId, Long perusahaanId, Long cabangId, Long loginAt) {
        return jwtUtil.generateRefreshToken(email, userId, perusahaanId, cabangId, true, loginAt);
    }

    private String generateRefreshToken(String email, Long userId, Long perusahaanId, Long cabangId, boolean mfa,
            Long loginAt) {
        return jwtUtil.generateRefreshToken(email, userId, perusahaanId, cabangId, mfa, loginAt);
    }

    /** Membership yang cocok dengan perusahaan terpilih pada sesi (JWT). Null bila tak ada. */
    private UserPerusahaan resolveSelectedMembership(User user) {
        return resolveSelectedMembership(user, JwtContext.getCurrentPerusahaanId());
    }

    /**
     * Sama seperti {@link #resolveSelectedMembership(User)}, tapi perusahaanId terpilih
     * diberikan secara eksplisit — dipakai saat SecurityContext/JwtContext tidak tersedia
     * (mis. endpoint /auth/refresh yang di-skip dari JwtAuthenticationFilter), sehingga
     * tenant terpilih harus dibaca dari klaim token lain (refresh token), bukan JwtContext.
     */
    private UserPerusahaan resolveSelectedMembership(User user, Long perusahaanId) {
        if (perusahaanId == null) {
            // SuperAdmin / membership global: tidak terikat tenant, JWT tanpa perusahaanId.
            // Ambil membership global (perusahaan null) agar role tetap ter-resolve saat /me.
            return userPerusahaanRepository.findByUserIdAndStatus(user.getId(), "1").stream()
                    .filter(m -> m.getPerusahaan() == null)
                    .findFirst()
                    .orElse(null);
        }
        return userPerusahaanRepository.findByUserIdAndPerusahaanId(user.getId(), perusahaanId).orElse(null);
    }

    private List<TenantOptionResponse> toTenantOptions(List<UserPerusahaan> memberships) {
        return memberships.stream()
                // Membership global (perusahaan null, mis. SuperAdmin) bukan tenant yang bisa dipilih.
                .filter(m -> m.getPerusahaan() != null)
                .map(m -> TenantOptionResponse.builder()
                        .perusahaanId(m.getPerusahaan() != null ? m.getPerusahaan().getId() : null)
                        .namaPerusahaan(m.getPerusahaan() != null ? m.getPerusahaan().getNamaPerusahaan() : null)
                        .role(m.getRole() != null ? m.getRole().getName() : null)
                        .statusPlatform(m.getPerusahaan() != null ? m.getPerusahaan().getStatusPlatform() : null)
                        .build())
                .toList();
    }

    /**
     * Membangun UserResponse dari identitas user + membership pada tenant terpilih.
     */
    private UserResponse buildUserResponse(User user, UserPerusahaan membership) {
        return buildUserResponse(user, membership, JwtContext.getCurrentMfaVerified());
    }

    private UserResponse buildUserResponse(User user, UserPerusahaan membership, boolean mfaVerified) {
        Role role = membership != null ? membership.getRole() : null;
        Perusahaan perusahaan = membership != null ? membership.getPerusahaan() : null;
        Cabang cabang = membership != null ? membership.getCabang() : null;

        // Permission efektif: override tenant bila ada, jika tidak default seed.
        List<String> permissions = role != null
                ? permissionCacheService.resolvePermissionCodes(role.getId(),
                        perusahaan != null ? perusahaan.getId() : null)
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
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .statusPlatform(perusahaan != null ? perusahaan.getStatusPlatform() : null)
                .platformExpiredAt(perusahaan != null ? perusahaan.getPlatformExpiredAt() : null)
                .platformGraceUntil(perusahaan != null ? perusahaan.getPlatformGraceUntil() : null)
                .trialEndedAt(perusahaan != null ? perusahaan.getTrialEndedAt() : null)
                .platformLimitedUntil(perusahaan != null ? perusahaan.getPlatformLimitedUntil() : null)
                .platformSuspendedUntil(perusahaan != null ? perusahaan.getPlatformSuspendedUntil() : null)
                .terminatedAt(perusahaan != null ? perusahaan.getTerminatedAt() : null)
                .onboardingCompleted(perusahaan != null && Boolean.TRUE.equals(perusahaan.getOnboardingCompleted()))
                .perusahaanId(perusahaan != null ? perusahaan.getId() : null)
                .namaPerusahaan(perusahaan != null ? perusahaan.getNamaPerusahaan() : null)
                .cabangId(cabang != null ? cabang.getId() : null)
                .namaCabang(cabang != null ? cabang.getNamaCabang() : null)
                .permissions(permissions)
                .totpEnabled(Boolean.TRUE.equals(user.getTotpEnabled()))
                .mfaVerified(mfaVerified)
                .build();
    }

    /**
     * Tandai sesi saat ini lolos gate 2FA: terbitkan ulang access &amp; refresh token
     * dengan klaim mfa=true (mempertahankan tenant/role aktif). Dipanggil setelah
     * kode Google Authenticator tervalidasi.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> markMfaVerified(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        UserPerusahaan membership = resolveSelectedMembership(user);
        Long perusahaanId = membership != null && membership.getPerusahaan() != null
                ? membership.getPerusahaan().getId() : null;
        Long cabangId = membership != null && membership.getCabang() != null
                ? membership.getCabang().getId() : null;
        String role = membership != null && membership.getRole() != null
                ? membership.getRole().getName() : null;

        // Pertahankan loginAt sesi berjalan — verifikasi 2FA tidak boleh diam-diam
        // memperpanjang umur sesi melewati batas absolut.
        Long loginAt = JwtContext.getCurrentLoginAt();
        if (loginAt == null) {
            loginAt = System.currentTimeMillis(); // access token pre-migrasi tanpa klaim loginAt
        }

        Map<String, Object> response = new HashMap<>();
        response.put("token_type", "Bearer");
        response.put("access_token",
                jwtUtil.generateToken(email, role, user.getId(), perusahaanId, cabangId, true, loginAt));
        response.put("refresh_token",
                jwtUtil.generateRefreshToken(email, user.getId(), perusahaanId, cabangId, true, loginAt));
        response.put("data", buildUserResponse(user, membership, true));
        return response;
    }
}
