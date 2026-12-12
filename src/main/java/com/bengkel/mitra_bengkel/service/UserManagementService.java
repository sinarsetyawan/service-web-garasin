package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.user.CreateUserRequest;
import com.bengkel.mitra_bengkel.dto.user.EmailLookupResponse;
import com.bengkel.mitra_bengkel.dto.user.UpdateUserRequest;
import com.bengkel.mitra_bengkel.dto.user.UserManagementResponse;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.entity.UserPerusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.entity.Mekanik;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.MekanikCabangRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import com.bengkel.mitra_bengkel.repository.UserPerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserManagementService {

    private static final Logger log = LoggerFactory.getLogger(UserManagementService.class);

    private final UserRepository userRepository;
    private final UserPerusahaanRepository userPerusahaanRepository;
    private final RoleRepository roleRepository;
    private final CabangRepository cabangRepository;
    private final PerusahaanRepository perusahaanRepository;
    private final PasswordEncoder passwordEncoder;
    private final MekanikService mekanikService;
    private final com.bengkel.mitra_bengkel.repository.MekanikRepository mekanikRepository;
    private final MekanikCabangRepository mekanikCabangRepository;

    private static boolean isMekanikRole(Role role) {
        return role != null && "mekanik".equalsIgnoreCase(role.getName());
    }

    @Transactional(readOnly = true)
    public PaginationResponse<UserManagementResponse> getAllUsersWithPagination(
            int page, int perPage,
            String search, String status, Long roleId, Long cabangId,
            Long perusahaanId, String excludeRoleName) {

        String searchPattern = null;
        if (search != null && !search.trim().isEmpty()) {
            String trimmedSearch = search.trim();
            if (trimmedSearch.length() < 3) {
                log.warn("Search string terlalu pendek: '{}' - minimum 3 karakter diperlukan", trimmedSearch);
                throw new BusinessException("Minimal 3 karakter untuk pencarian");
            }
            searchPattern = trimmedSearch + "%";
        }

        String validatedStatus = (status != null && !status.trim().isEmpty()) ? status.trim() : null;

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());

        String normalizedExcludeRole = (excludeRoleName != null && !excludeRoleName.isBlank())
                ? excludeRoleName.trim().toLowerCase()
                : null;

        Page<UserPerusahaan> membershipPage = userPerusahaanRepository.findAllWithFilter(
                perusahaanId, cabangId, roleId, validatedStatus, searchPattern, normalizedExcludeRole, pageable);

        List<UserManagementResponse> data = membershipPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();

        log.info("getAllUsersWithPagination: {} data ditemukan (page {}/{})",
                data.size(), page, membershipPage.getTotalPages());

        return PaginationResponse.<UserManagementResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(membershipPage.getTotalElements())
                .totalPages(membershipPage.getTotalPages())
                .hasNext(membershipPage.hasNext())
                .hasPrevious(membershipPage.hasPrevious())
                .build();
    }

    @Transactional(readOnly = true)
    public UserManagementResponse getUserById(Long id, Long perusahaanId) {
        return mapToResponse(findMembershipScoped(id, perusahaanId));
    }

    /** Membership user pada perusahaan tertentu; bila perusahaanId null ambil membership pertama. */
    private UserPerusahaan findMembershipScoped(Long userId, Long perusahaanId) {
        if (perusahaanId != null) {
            return userPerusahaanRepository.findByUserIdAndPerusahaanId(userId, perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan di perusahaan ini"));
        }
        return userPerusahaanRepository.findByUserId(userId).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
    }

    /** Cek apakah email sudah terdaftar dan apakah sudah menjadi anggota perusahaan aktif. */
    @Transactional(readOnly = true)
    public EmailLookupResponse lookupByEmail(String email, Long perusahaanId) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return EmailLookupResponse.builder().exists(false).build();
        }
        boolean member = perusahaanId != null
                && userPerusahaanRepository.findByUserIdAndPerusahaanId(user.getId(), perusahaanId).isPresent();
        return EmailLookupResponse.builder()
                .exists(true)
                .nama(user.getNama())
                .alreadyMember(member)
                .build();
    }

    public UserManagementResponse createUser(CreateUserRequest request, Long perusahaanId) {
        Perusahaan perusahaan = perusahaanRepository.findById(perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Perusahaan tidak ditemukan"));

        Role role = resolveRole(request.getRoleId(), request.getRoleName());

        // Untuk role Mekanik: penempatan multi-cabang via cabangIds; cabang "home"
        // membership = cabang pertama terpilih (untuk tampilan/filter daftar user).
        boolean mekanikRole = isMekanikRole(role);
        if (mekanikRole && (request.getCabangIds() == null || request.getCabangIds().isEmpty())) {
            throw new BusinessException("Pilih minimal satu cabang penempatan untuk mekanik");
        }
        Long homeCabangId = mekanikRole ? request.getCabangIds().get(0) : request.getCabangId();

        Cabang cabang = null;
        if (homeCabangId != null) {
            cabang = cabangRepository.findById(homeCabangId)
                    .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        }

        // Reuse identitas bila email sudah ada (petugas yang juga kerja di perusahaan lain).
        User user = userRepository.findByEmail(request.getEmail()).orElse(null);
        if (user == null) {
            user = User.builder()
                    .email(request.getEmail())
                    .password(passwordEncoder.encode(request.getPassword()))
                    .nama(request.getNama())
                    .noTelepon(request.getNoTelepon())
                    .alamat(request.getAlamat())
                    .emailVerified(false)
                    .build();
            user = userRepository.save(user);
        } else if (userPerusahaanRepository.findByUserIdAndPerusahaanId(user.getId(), perusahaanId).isPresent()) {
            throw new BusinessException("User sudah terdaftar di perusahaan ini");
        }

        UserPerusahaan membership = UserPerusahaan.builder()
                .user(user)
                .perusahaan(perusahaan)
                .role(role)
                .cabang(cabang)
                .status(request.getStatus() != null ? request.getStatus() : "1")
                .build();
        membership = userPerusahaanRepository.save(membership);

        // Role Mekanik: buat/tautkan profil mekanik + penempatan multi-cabang.
        if (mekanikRole) {
            mekanikService.linkOrCreateForUser(user, request.getSpesialisasi(),
                    request.getPengalaman(), request.getCabangIds(), perusahaanId);
        }

        log.info("Membership dibuat: email={}, perusahaanId={}", user.getEmail(), perusahaanId);
        return mapToResponse(membership);
    }

    /**
     * Verifikasi password lama milik user (dipakai saat user mengganti password sendiri).
     * Lempar BusinessException bila password lama kosong atau tidak cocok.
     */
    @Transactional(readOnly = true)
    public void assertCurrentPassword(Long userId, String rawCurrentPassword) {
        if (rawCurrentPassword == null || rawCurrentPassword.isBlank()) {
            throw new BusinessException("Password lama wajib diisi");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        if (user.getPassword() == null || !passwordEncoder.matches(rawCurrentPassword, user.getPassword())) {
            throw new BusinessException("Password lama salah");
        }
    }

    public UserManagementResponse updateUser(Long id, UpdateUserRequest request, Long perusahaanId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        // Update identitas (berlaku lintas perusahaan)
        if (request.getNama() != null) user.setNama(request.getNama());
        if (request.getNoTelepon() != null) user.setNoTelepon(request.getNoTelepon());
        if (request.getAlamat() != null) user.setAlamat(request.getAlamat());
        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            com.bengkel.mitra_bengkel.util.PasswordPolicy.validate(request.getNewPassword());
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }
        userRepository.save(user);

        // Update data keanggotaan (status/role/cabang) pada perusahaan terkait
        boolean membershipChange = request.getStatus() != null || request.getRoleId() != null
                || request.getRoleName() != null || request.getCabangId() != null;
        UserPerusahaan membership = null;
        if (perusahaanId != null) {
            membership = userPerusahaanRepository.findByUserIdAndPerusahaanId(id, perusahaanId).orElse(null);
        } else if (membershipChange) {
            List<UserPerusahaan> memberships = userPerusahaanRepository.findByUserId(id);
            if (memberships.size() == 1) {
                membership = memberships.get(0);
            }
        }

        if (membership != null) {
            if (request.getStatus() != null) membership.setStatus(request.getStatus());
            if (request.getRoleId() != null || request.getRoleName() != null) {
                Role role = resolveRole(request.getRoleId(), request.getRoleName());
                membership.setRole(role);
            }
            if (request.getCabangId() != null) {
                Cabang cabang = cabangRepository.findById(request.getCabangId())
                        .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
                membership.setCabang(cabang);
            }
            membership = userPerusahaanRepository.save(membership);
        } else {
            membership = userPerusahaanRepository.findByUserId(id).stream().findFirst().orElse(null);
        }

        // Role Mekanik: upsert profil (spesialisasi/pengalaman) + resync cabang.
        // Identitas & status mekanik kini ikut User/UserPerusahaan (tak perlu di-sync ke tabel mekanik).
        if (membership != null && isMekanikRole(membership.getRole())) {
            mekanikService.linkOrCreateForUser(user, request.getSpesialisasi(),
                    request.getPengalaman(), request.getCabangIds(), perusahaanId);
        }

        log.info("User diupdate: id={}", id);
        return membership != null ? mapToResponse(membership) : mapIdentityOnly(user);
    }

    public Boolean deactivateUser(Long id, Long perusahaanId) {
        if (perusahaanId != null) {
            UserPerusahaan membership = userPerusahaanRepository
                    .findByUserIdAndPerusahaanId(id, perusahaanId).orElse(null);
            if (membership == null) {
                return false;
            }
            membership.setStatus("0");
            membership.setLeftAt(LocalDateTime.now());
            userPerusahaanRepository.save(membership);
            // Mekanik: visibilitas dropdown otomatis mengikuti status membership ini.
            log.info("Membership dinonaktifkan: userId={}, perusahaanId={}", id, perusahaanId);
            return true;
        }

        // Superadmin: nonaktifkan seluruh membership user
        List<UserPerusahaan> memberships = userPerusahaanRepository.findByUserId(id);
        if (memberships.isEmpty()) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        memberships.forEach(m -> {
            m.setStatus("0");
            m.setLeftAt(now);
        });
        userPerusahaanRepository.saveAll(memberships);
        log.info("Semua membership user dinonaktifkan: id={}", id);
        return true;
    }

    private Role resolveRole(Long roleId, String roleName) {
        if (roleName != null && !roleName.isBlank()) {
            return roleRepository.findByNameIgnoreCase(roleName.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));
        }
        if (roleId != null) {
            return roleRepository.findById(roleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));
        }
        return roleRepository.findByNameIgnoreCase("Kasir")
                .orElseThrow(() -> new BusinessException("Role default 'Kasir' tidak ditemukan"));
    }

    private UserManagementResponse mapToResponse(UserPerusahaan m) {
        User u = m.getUser();
        UserManagementResponse.UserManagementResponseBuilder b = UserManagementResponse.builder()
                .id(u.getId())
                .email(u.getEmail())
                .nama(u.getNama())
                .noTelepon(u.getNoTelepon())
                .alamat(u.getAlamat())
                .status(m.getStatus())
                .roleId(m.getRole() != null ? m.getRole().getId() : null)
                .roleNama(m.getRole() != null ? m.getRole().getName() : null)
                .perusahaanId(m.getPerusahaan() != null ? m.getPerusahaan().getId() : null)
                .cabangId(m.getCabang() != null ? m.getCabang().getId() : null)
                .namaCabang(m.getCabang() != null ? m.getCabang().getNamaCabang() : null)
                .googleId(u.getGoogleId())
                .profilePicture(u.getProfilePicture())
                .emailVerified(u.getEmailVerified())
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt());

        // Lengkapi atribut profil mekanik bila user ber-role Mekanik.
        if (isMekanikRole(m.getRole())) {
            mekanikRepository.findByUserId(u.getId()).ifPresent(mek -> {
                b.kodeMekanik(mek.getKodeMekanik())
                 .spesialisasi(mek.getSpesialisasi())
                 .pengalaman(mek.getPengalaman())
                 .cabangIds(mekanikCabangRepository.findByMekanikId(mek.getId()).stream()
                        .filter(mc -> "1".equals(mc.getStatus()))
                        .map(mc -> mc.getCabang().getId())
                        .collect(java.util.stream.Collectors.toList()));
            });
        }
        return b.build();
    }

    private UserManagementResponse mapIdentityOnly(User u) {
        return UserManagementResponse.builder()
                .id(u.getId())
                .email(u.getEmail())
                .nama(u.getNama())
                .noTelepon(u.getNoTelepon())
                .alamat(u.getAlamat())
                .googleId(u.getGoogleId())
                .profilePicture(u.getProfilePicture())
                .emailVerified(u.getEmailVerified())
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt())
                .build();
    }
}
