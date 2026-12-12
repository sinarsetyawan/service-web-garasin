package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PerusahaanRoleOverridePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface PerusahaanRoleOverridePermissionRepository
        extends JpaRepository<PerusahaanRoleOverridePermission, Long> {

    List<PerusahaanRoleOverridePermission> findByOverrideId(Long overrideId);

    @Modifying
    @Transactional
    void deleteByOverrideId(Long overrideId);

    /** Kode permission efektif dari override tenant untuk (perusahaan, role). */
    @Query("SELECT p.permission.code FROM PerusahaanRoleOverridePermission p "
            + "WHERE p.override.perusahaan.id = :perusahaanId AND p.override.role.id = :roleId")
    List<String> findPermissionCodes(@Param("perusahaanId") Long perusahaanId, @Param("roleId") Long roleId);
}
