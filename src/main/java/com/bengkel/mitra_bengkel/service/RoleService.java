package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.role.PermissionResponse;
import com.bengkel.mitra_bengkel.dto.role.RoleOptionResponse;
import com.bengkel.mitra_bengkel.dto.role.RoleRequest;
import com.bengkel.mitra_bengkel.dto.role.RoleResponse;
import com.bengkel.mitra_bengkel.entity.Permission;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.PerusahaanRoleOverride;
import com.bengkel.mitra_bengkel.entity.PerusahaanRoleOverridePermission;
import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.entity.RolePermission;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.PermissionRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRoleOverridePermissionRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRoleOverrideRepository;
import com.bengkel.mitra_bengkel.repository.RolePermissionRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import com.bengkel.mitra_bengkel.repository.UserPerusahaanRepository;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    private static final Logger log = LoggerFactory.getLogger(RoleService.class);

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserPerusahaanRepository userPerusahaanRepository;
    private final PermissionCacheService permissionCacheService;
    private final PerusahaanRoleOverrideRepository overrideRepository;
    private final PerusahaanRoleOverridePermissionRepository overridePermissionRepository;
    private final TenantResolver tenantResolver;

    private static final List<String> EXCLUDED_ROLES = List.of("superadmin", "owner");

    /**
     * Role yang disembunyikan dari daftar bagi pemanggil non-SuperAdmin. Sengaja
     * terpisah dari {@link #EXCLUDED_ROLES} (yang juga memuat {@code owner}):
     * di halaman Role, baris Owner tetap harus tampil sebagai non-overridable.
     */
    private static final List<String> SUPERADMIN_ONLY_ROLES = List.of("superadmin");

    /**
     * Permission menu platform-level. Hanya SuperAdmin yang boleh memberikannya;
     * Owner tidak, agar tenant tidak bisa membuka data lintas-perusahaan lewat
     * override. Harus konsisten dengan SUPERADMIN_ROUTES di ProtectedRoute.tsx.
     */
    private static final List<String> SUPERADMIN_ONLY_PERMISSIONS =
            List.of("MENU_PERUSAHAAN", "USER_LINTAS_PERUSAHAAN", "MENU_MASTER_PARAMETER");

    @Transactional(readOnly = true)
    public PaginationResponse<RoleResponse> findAll(int page, int perPage, String search) {
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("id").ascending());
        boolean isSuperAdmin = JwtContext.hasRole("SuperAdmin");
        boolean hasSearch = search != null && !search.trim().isEmpty();

        // Role SuperAdmin hanya terlihat oleh SuperAdmin. Difilter di query agar
        // totalItems/pagination tetap akurat dan datanya tak terkirim ke client.
        Page<Role> rolePage;
        if (hasSearch) {
            rolePage = isSuperAdmin
                    ? roleRepository.searchByKeyword(search.trim(), pageable)
                    : roleRepository.searchByKeywordExcludingNames(search.trim(), SUPERADMIN_ONLY_ROLES, pageable);
        } else {
            rolePage = isSuperAdmin
                    ? roleRepository.findAll(pageable)
                    : roleRepository.findExcludingNames(SUPERADMIN_ONLY_ROLES, pageable);
        }

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        List<RoleResponse> data = rolePage.getContent().stream()
                .map(r -> mapToResponse(r, perusahaanId))
                .collect(Collectors.toList());

        return PaginationResponse.<RoleResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(rolePage.getTotalElements())
                .totalPages(rolePage.getTotalPages())
                .hasNext(rolePage.hasNext())
                .hasPrevious(rolePage.hasPrevious())
                .build();
    }

    @Transactional(readOnly = true)
    public PaginationResponse<RoleResponse> findAllCabang(int page, int perPage, String search) {
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("id").ascending());
        Page<Role> rolePage;
        if (search != null && !search.trim().isEmpty()) {
            rolePage = roleRepository.searchByKeywordExcludingNames(search.trim(), EXCLUDED_ROLES, pageable);
        } else {
            rolePage = roleRepository.findExcludingNames(EXCLUDED_ROLES, pageable);
        }

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        List<RoleResponse> data = rolePage.getContent().stream()
                .map(r -> mapToResponse(r, perusahaanId))
                .collect(Collectors.toList());

        return PaginationResponse.<RoleResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(rolePage.getTotalElements())
                .totalPages(rolePage.getTotalPages())
                .hasNext(rolePage.hasNext())
                .hasPrevious(rolePage.hasPrevious())
                .build();
    }

    /**
     * Daftar role ringkas (id/name/description) untuk dropdown — tanpa memuat
     * permissions sehingga payload jauh lebih kecil. Exclude SuperAdmin & Owner.
     */
    @Transactional(readOnly = true)
    public List<RoleOptionResponse> findAllCabangOptions() {
        return roleRepository.findAllExcludingNames(EXCLUDED_ROLES).stream()
                .map(r -> RoleOptionResponse.builder()
                        .id(r.getId())
                        .name(r.getName())
                        .description(r.getDescription())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RoleResponse findById(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));
        return mapToResponse(role, tenantResolver.currentPerusahaanId());
    }

    public RoleResponse create(RoleRequest request) {
        log.info("Membuat role baru: {}", request.getName());

        roleRepository.findByName(request.getName()).ifPresent(r -> {
            throw new BusinessException("Nama role sudah digunakan");
        });

        Role role = Role.builder()
                .name(request.getName())
                .description(request.getDescription() != null ? request.getDescription() : "")
                .build();
        Role saved = roleRepository.save(role);

        savePermissions(saved, request.getPermissionIds());
        return mapToResponse(saved, null);
    }

    public RoleResponse update(Long id, RoleRequest request) {
        log.info("Update role id: {}", id);

        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));

        roleRepository.findByName(request.getName()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new BusinessException("Nama role sudah digunakan");
            }
        });

        role.setName(request.getName());
        if (request.getDescription() != null) {
            role.setDescription(request.getDescription());
        }
        Role saved = roleRepository.save(role);

        rolePermissionRepository.deleteByRoleId(id);
        rolePermissionRepository.flush();
        savePermissions(saved, request.getPermissionIds());

        // Nama role bisa berubah — evict semua agar enforcement langsung konsisten.
        permissionCacheService.evictAll();
        return mapToResponse(saved, null);
    }

    public void delete(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));

        if (userPerusahaanRepository.existsByRoleId(id)) {
            throw new BusinessException("Role tidak dapat dihapus karena masih digunakan oleh user");
        }

        rolePermissionRepository.deleteByRoleId(id);
        roleRepository.delete(role);
        permissionCacheService.evictRole(role.getName());
        log.info("Role id {} dihapus", id);
    }

    private void savePermissions(Role role, List<Long> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return;
        }
        List<Permission> permissions = permissionRepository.findAllById(permissionIds);
        List<RolePermission> mappings = new ArrayList<>();
        for (Permission p : permissions) {
            mappings.add(RolePermission.builder().role(role).permission(p).build());
        }
        rolePermissionRepository.saveAll(mappings);
    }

    /**
     * Memetakan role ke response dengan permission EFEKTIF untuk tenant aktif:
     * bila tenant punya override untuk role ini, permission &amp; flag {@code overridden}
     * mengikuti override; jika tidak, memakai default seed ({@code role_permissions}).
     * {@code perusahaanId} null → selalu tampilkan default (mis. hasil create/update global).
     */
    private RoleResponse mapToResponse(Role role, Long perusahaanId) {
        boolean overridden = perusahaanId != null
                && overrideRepository.existsByPerusahaanIdAndRoleId(perusahaanId, role.getId());

        List<Permission> permissions;
        if (overridden) {
            PerusahaanRoleOverride header = overrideRepository
                    .findByPerusahaanIdAndRoleId(perusahaanId, role.getId()).orElse(null);
            permissions = header == null ? Collections.emptyList()
                    : overridePermissionRepository.findByOverrideId(header.getId()).stream()
                            .map(PerusahaanRoleOverridePermission::getPermission)
                            .collect(Collectors.toList());
        } else {
            permissions = rolePermissionRepository.findByRoleId(role.getId()).stream()
                    .map(RolePermission::getPermission)
                    .collect(Collectors.toList());
        }

        List<PermissionResponse> perms = permissions.stream()
                .map(p -> PermissionResponse.builder()
                        .id(p.getId())
                        .code(p.getCode())
                        .description(p.getDescription())
                        .build())
                .sorted((a, b) -> a.getCode().compareTo(b.getCode()))
                .collect(Collectors.toList());

        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(perms)
                .overridden(overridden)
                .build();
    }

    // ─── Per-tenant override ────────────────────────────────────────────────────

    /**
     * Simpan/replace override permission sebuah role bawaan untuk tenant aktif.
     * Hanya Owner &amp; SuperAdmin. Role {@code Owner}/{@code SuperAdmin} tidak boleh
     * di-override agar tak terjadi self-lockout.
     */
    public RoleResponse saveOverride(Long roleId, List<Long> permissionIds) {
        assertCanManageOverride();
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));
        assertRoleOverridable(role);
        assertPermissionsAllowed(permissionIds);

        PerusahaanRoleOverride header = overrideRepository
                .findByPerusahaanIdAndRoleId(perusahaan.getId(), role.getId())
                .orElseGet(() -> PerusahaanRoleOverride.builder()
                        .perusahaan(perusahaan)
                        .role(role)
                        .createdAt(LocalDateTime.now())
                        .createdBy(JwtContext.getCurrentUserId())
                        .build());
        header.setUpdatedAt(LocalDateTime.now());
        header.setUpdatedBy(JwtContext.getCurrentUserId());
        PerusahaanRoleOverride savedHeader = overrideRepository.save(header);

        // Replace: buang detail lama, tulis ulang sesuai permissionIds.
        overridePermissionRepository.deleteByOverrideId(savedHeader.getId());
        overridePermissionRepository.flush();
        if (permissionIds != null && !permissionIds.isEmpty()) {
            List<Permission> perms = permissionRepository.findAllById(permissionIds);
            List<PerusahaanRoleOverridePermission> rows = new ArrayList<>();
            for (Permission p : perms) {
                rows.add(PerusahaanRoleOverridePermission.builder()
                        .override(savedHeader)
                        .permission(p)
                        .build());
            }
            overridePermissionRepository.saveAll(rows);
        }

        permissionCacheService.evictRole(role.getName());
        log.info("Override role '{}' disimpan untuk perusahaan {}", role.getName(), perusahaan.getId());
        return mapToResponse(role, perusahaan.getId());
    }

    /** Hapus override role untuk tenant aktif → kembali ke default seed. */
    public RoleResponse resetOverride(Long roleId) {
        assertCanManageOverride();
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));

        overrideRepository.findByPerusahaanIdAndRoleId(perusahaan.getId(), role.getId())
                .ifPresent(header -> {
                    overridePermissionRepository.deleteByOverrideId(header.getId());
                    overrideRepository.delete(header);
                });

        permissionCacheService.evictRole(role.getName());
        log.info("Override role '{}' di-reset untuk perusahaan {}", role.getName(), perusahaan.getId());
        return mapToResponse(role, perusahaan.getId());
    }

    private void assertCanManageOverride() {
        if (!JwtContext.hasRole("Owner") && !JwtContext.hasRole("SuperAdmin")) {
            throw new BusinessException("Hanya Owner atau SuperAdmin yang dapat mengatur override akses role");
        }
    }

    /**
     * Cegah non-SuperAdmin memberikan permission menu platform-level lewat
     * override. UI sudah menyembunyikannya, tapi request langsung ke endpoint
     * tetap harus ditolak.
     */
    private void assertPermissionsAllowed(List<Long> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) return;
        if (JwtContext.hasRole("SuperAdmin")) return;

        List<String> forbidden = permissionRepository.findAllById(permissionIds).stream()
                .map(Permission::getCode)
                .filter(code -> code != null && SUPERADMIN_ONLY_PERMISSIONS.contains(code))
                .distinct()
                .collect(Collectors.toList());

        if (!forbidden.isEmpty()) {
            throw new BusinessException(
                    "Permission " + String.join(", ", forbidden) + " hanya dapat diatur oleh SuperAdmin");
        }
    }

    private void assertRoleOverridable(Role role) {
        if (role.getName() != null && EXCLUDED_ROLES.contains(role.getName().toLowerCase())) {
            throw new BusinessException("Role " + role.getName() + " tidak dapat di-override");
        }
    }
}
