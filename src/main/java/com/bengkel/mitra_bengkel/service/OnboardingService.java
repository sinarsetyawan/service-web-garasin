package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.mekanik.CreateMekanikRequest;
import com.bengkel.mitra_bengkel.dto.user.CreateUserRequest;
import com.bengkel.mitra_bengkel.dto.layanan.CreateLayananRequest;
import com.bengkel.mitra_bengkel.dto.onboarding.OnboardingCabangRequest;
import com.bengkel.mitra_bengkel.dto.onboarding.OnboardingProfilRequest;
import com.bengkel.mitra_bengkel.dto.onboarding.OnboardingStatusResponse;
import com.bengkel.mitra_bengkel.dto.user.CreateUserRequest;
import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.*;
import com.bengkel.mitra_bengkel.util.CabangCodeUtil;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class OnboardingService {

    private final UserRepository userRepository;
    private final UserPerusahaanRepository userPerusahaanRepository;
    private final PerusahaanRepository perusahaanRepository;
    private final CabangRepository cabangRepository;
    private final MekanikRepository mekanikRepository;
    private final LayananService layananService;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantResolver tenantResolver;
    private final UserManagementService userManagementService;

    @Transactional(readOnly = true)
    public OnboardingStatusResponse getStatus(Long userId) {
        User user = findUser(userId);
        UserPerusahaan membership = currentMembership(userId);
        Perusahaan p = membership.getPerusahaan();
        Cabang c = membership.getCabang();

        return OnboardingStatusResponse.builder()
                .onboardingCompleted(p != null && Boolean.TRUE.equals(p.getOnboardingCompleted()))
                .emailVerified(Boolean.TRUE.equals(user.getEmailVerified()))
                .namaPerusahaan(p != null ? p.getNamaPerusahaan() : null)
                .telepon(p != null ? p.getTelepon() : null)
                .alamat(p != null ? p.getAlamat() : null)
                .logo(p != null ? p.getLogo() : null)
                .namaCabang(c != null ? c.getNamaCabang() : null)
                .alamatCabang(c != null ? c.getAlamat() : null)
                .teleponCabang(c != null ? c.getTelepon() : null)
                .statusPlatform(p != null ? p.getStatusPlatform() : null)
                .trialStartedAt(p != null ? p.getTrialStartedAt() : null)
                .platformExpiredAt(p != null ? p.getPlatformExpiredAt() : null)
                .build();
    }

    @Transactional
    public void saveProfil(Long userId, OnboardingProfilRequest request) {
        Perusahaan p = currentMembership(userId).getPerusahaan();

        p.setNamaPerusahaan(request.getNamaPerusahaan());
        p.setTelepon(request.getTelepon());
        p.setAlamat(request.getAlamat());
        // Logo tidak diunggah saat onboarding — hanya via tab Perusahaan setelah login
        // (menghindari file menumpuk dari tenant yang sekadar coba-coba).
        perusahaanRepository.save(p);
        log.info("Onboarding step 2 (profil) saved for perusahaanId={}", p.getId());
    }

    @Transactional
    public void saveCabang(Long userId, OnboardingCabangRequest request) {
        UserPerusahaan membership = currentMembership(userId);
        Perusahaan p = membership.getPerusahaan();
        Cabang c = membership.getCabang();

        if (c == null) {
            // Cabang belum dibuat saat registrasi; buat sekarang mengikuti mekanisme createCabangAsync
            Integer lastNomor = cabangRepository.findMaxNomorUrutByPerusahaanId(p.getId());
            int nextNomor = (lastNomor == null) ? 1 : lastNomor + 1;
            String generatedCode = CabangCodeUtil.generateKodeCabang(p.getId(), nextNomor);

            if (cabangRepository.existsByKodeCabang(generatedCode)) {
                throw new BusinessException("Kode cabang sudah terdaftar: " + generatedCode);
            }

            c = Cabang.builder()
                    .kodeCabang(generatedCode)
                    .namaCabang(request.getNamaCabang())
                    .alamat(request.getAlamat())
                    .telepon(request.getTelepon())
                    .perusahaan(p)
                    .nomorUrut(nextNomor)
                    .status("1")
                    .createdAt(LocalDateTime.now())
                    .build();
            c = cabangRepository.save(c);

            // Tautkan cabang utama ke membership user pada perusahaan ini
            membership.setCabang(c);
            userPerusahaanRepository.save(membership);
            log.info("Onboarding step 3 (cabang) created with kodeCabang={} for cabangId={}",
                    c.getKodeCabang(), c.getId());
        } else {
            c.setNamaCabang(request.getNamaCabang());
            if (request.getAlamat() != null) c.setAlamat(request.getAlamat());
            if (request.getTelepon() != null) c.setTelepon(request.getTelepon());
            cabangRepository.save(c);
            log.info("Onboarding step 3 (cabang) updated for cabangId={}", c.getId());
        }
    }

    @Transactional
    public void addUser(Long currentUserId, CreateUserRequest request) {
        UserPerusahaan currentMembership = currentMembership(currentUserId);
        Perusahaan p = currentMembership.getPerusahaan();
        Cabang cabang = currentMembership.getCabang();

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));

        // Reuse identitas bila email sudah ada (mis. petugas yang juga kerja di perusahaan lain),
        // selama belum jadi anggota perusahaan ini.
        User newUser = userRepository.findByEmail(request.getEmail()).orElse(null);
        if (newUser == null) {
            newUser = User.builder()
                    .email(request.getEmail())
                    .nama(request.getNama())
                    .password(passwordEncoder.encode(request.getPassword()))
                    .noTelepon(request.getNoTelepon())
                    .emailVerified(false)
                    .build();
            newUser = userRepository.save(newUser);
        } else if (userPerusahaanRepository.findByUserIdAndPerusahaanId(newUser.getId(), p.getId()).isPresent()) {
            throw new BusinessException("User sudah terdaftar di perusahaan ini");
        }

        UserPerusahaan membership = UserPerusahaan.builder()
                .user(newUser)
                .perusahaan(p)
                .role(role)
                .cabang(cabang)
                .status("1")
                .build();
        userPerusahaanRepository.save(membership);
        log.info("Onboarding step 4a: user '{}' added to perusahaanId={}", request.getEmail(), p.getId());
    }

    @Transactional
    public void addMekanik(Long userId, CreateMekanikRequest request) {
        UserPerusahaan membership = currentMembership(userId);
        Perusahaan p = membership.getPerusahaan();

        // Mekanik = user ber-role Mekanik. Default penempatan ke cabang onboarding
        // bila daftar cabang tidak diisi.
        java.util.List<Long> cabangIds = request.getCabangIds();
        if ((cabangIds == null || cabangIds.isEmpty()) && membership.getCabang() != null) {
            cabangIds = java.util.List.of(membership.getCabang().getId());
        }

        CreateUserRequest createReq = CreateUserRequest.builder()
                .email(request.getEmail())
                .password(request.getPassword())
                .nama(request.getNama())
                .noTelepon(request.getNoHp())
                .alamat(request.getAlamat())
                .roleName("Mekanik")
                .spesialisasi(request.getSpesialisasi())
                .pengalaman(request.getPengalaman())
                .cabangIds(cabangIds)
                .status("1")
                .build();
        userManagementService.createUser(createReq, p.getId());
        log.info("Onboarding step 4b: mekanik '{}' added to perusahaanId={}", request.getNama(), p.getId());
    }

    @Transactional
    public void addLayanan(Long userId, CreateLayananRequest request) {
        Perusahaan p = currentMembership(userId).getPerusahaan();
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            cabangId = cabangRepository.findByPerusahaanId(p.getId()).stream()
                    .findFirst()
                    .map(Cabang::getId)
                    .orElseThrow(() -> new BusinessException("Belum ada cabang untuk perusahaan ini"));
        }
        layananService.saveLayanan(request, p.getId(), cabangId);
        log.info("Onboarding step 5: layanan '{}' added to perusahaanId={}", request.getNamaLayanan(), p.getId());
    }

    @Transactional
    public void complete(Long userId) {
        Perusahaan p = currentMembership(userId).getPerusahaan();

        p.setOnboardingCompleted(true);
        perusahaanRepository.save(p);
        log.info("Onboarding completed for perusahaanId={}", p.getId());
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
    }

    /** Membership user pada perusahaan yang sedang dipilih di sesi (JWT). */
    private UserPerusahaan currentMembership(Long userId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            throw new BusinessException("Sesi belum memilih perusahaan");
        }
        return userPerusahaanRepository.findByUserIdAndPerusahaanId(userId, perusahaanId)
                .orElseThrow(() -> new BusinessException("User tidak berelasi dengan perusahaan ini"));
    }
}
