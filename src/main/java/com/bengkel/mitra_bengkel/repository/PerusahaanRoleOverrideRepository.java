package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PerusahaanRoleOverride;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerusahaanRoleOverrideRepository extends JpaRepository<PerusahaanRoleOverride, Long> {

    Optional<PerusahaanRoleOverride> findByPerusahaanIdAndRoleId(Long perusahaanId, Long roleId);

    boolean existsByPerusahaanIdAndRoleId(Long perusahaanId, Long roleId);

    /** Role id yang punya override untuk tenant tsb — untuk menandai daftar role di UI. */
    @Query("SELECT o.role.id FROM PerusahaanRoleOverride o WHERE o.perusahaan.id = :perusahaanId")
    List<Long> findRoleIdsByPerusahaanId(@Param("perusahaanId") Long perusahaanId);
}
