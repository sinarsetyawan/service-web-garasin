package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    List<RolePermission> findByRoleId(Long roleId);

    List<RolePermission> findByPermissionId(Long permissionId);

    @Modifying
    @Transactional
    void deleteByRoleId(Long roleId);

    @Modifying
    @Transactional
    void deleteByPermissionId(Long permissionId);

    @Query("SELECT rp.permission.code FROM RolePermission rp WHERE rp.role.id = :roleId")
    List<String> findPermissionCodesByRoleId(@Param("roleId") Long roleId);
}
