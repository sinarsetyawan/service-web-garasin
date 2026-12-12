package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.repository.PerusahaanRoleOverridePermissionRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRoleOverrideRepository;
import com.bengkel.mitra_bengkel.repository.RolePermissionRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cache permission code per (role, tenant) untuk enforcement RBAC di JwtInterceptor.
 *
 * Role bersifat global, TAPI tiap perusahaan (tenant) dapat meng-override set
 * permission sebuah role — lihat {@code perusahaan_role_override}. Karena itu key
 * cache adalah komposit {@code roleName + "|" + perusahaanId}: default seed dan
 * override tiap tenant di-cache terpisah.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PermissionCacheService {

    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PerusahaanRoleOverrideRepository overrideRepository;
    private final PerusahaanRoleOverridePermissionRepository overridePermissionRepository;

    private final Cache<String, Set<String>> roleCodes = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(5))
            .maximumSize(500)
            .build();

    private static String cacheKey(String roleName, Long perusahaanId) {
        return roleName + "|" + (perusahaanId == null ? "-" : perusahaanId);
    }

    public Set<String> getPermissionCodes(String roleName, Long perusahaanId) {
        if (roleName == null || roleName.isBlank()) {
            return Collections.emptySet();
        }
        return roleCodes.get(cacheKey(roleName, perusahaanId), k -> loadPermissionCodes(roleName, perusahaanId));
    }

    public boolean hasAnyPermission(String roleName, Long perusahaanId, String[] requiredCodes) {
        Set<String> owned = getPermissionCodes(roleName, perusahaanId);
        for (String code : requiredCodes) {
            if (owned.contains(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Permission efektif untuk (role, tenant): pakai override tenant bila ada,
     * jika tidak fallback ke default seed ({@code role_permissions}). Dipakai baik
     * oleh enforcement maupun oleh AuthService untuk membangun /me & login.
     */
    public List<String> resolvePermissionCodes(Long roleId, Long perusahaanId) {
        if (roleId == null) {
            return List.of();
        }
        if (perusahaanId != null && overrideRepository.existsByPerusahaanIdAndRoleId(perusahaanId, roleId)) {
            return overridePermissionRepository.findPermissionCodes(perusahaanId, roleId);
        }
        return rolePermissionRepository.findPermissionCodesByRoleId(roleId);
    }

    public void evictAll() {
        roleCodes.invalidateAll();
    }

    /** Invalidasi semua entri cache untuk role tertentu (semua tenant). */
    public void evictRole(String roleName) {
        if (roleName == null) {
            return;
        }
        String prefix = roleName + "|";
        roleCodes.asMap().keySet().removeIf(k -> k.equals(roleName) || k.startsWith(prefix));
    }

    private Set<String> loadPermissionCodes(String roleName, Long perusahaanId) {
        Optional<Role> role = roleRepository.findByName(roleName);
        if (role.isEmpty()) {
            log.warn("PermissionCacheService - role '{}' tidak ditemukan, permission dianggap kosong", roleName);
            return Collections.emptySet();
        }
        return resolvePermissionCodes(role.get().getId(), perusahaanId).stream()
                .collect(Collectors.toUnmodifiableSet());
    }
}
