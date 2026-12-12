package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.UserPerusahaan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserPerusahaanRepository extends JpaRepository<UserPerusahaan, Long> {

    /** Semua membership user dengan status tertentu (bisa lebih dari satu = multi-aktif). */
    List<UserPerusahaan> findByUserIdAndStatus(Long userId, String status);

    /** Membership user pada satu perusahaan (untuk resolusi tenant terpilih & cek duplikat). */
    Optional<UserPerusahaan> findByUserIdAndPerusahaanId(Long userId, Long perusahaanId);

    Optional<UserPerusahaan> findByUserIdAndPerusahaanIdAndStatus(Long userId, Long perusahaanId, String status);

    List<UserPerusahaan> findByUserId(Long userId);

    /** Daftar petugas (membership) pada sebuah perusahaan. */
    List<UserPerusahaan> findByPerusahaanIdAndStatus(Long perusahaanId, String status);

    boolean existsByRoleId(Long roleId);

    @Query("SELECT up FROM UserPerusahaan up " +
            "JOIN up.user u " +
            "WHERE (:perusahaanId IS NULL OR up.perusahaan.id = :perusahaanId) " +
            "AND (:cabangId IS NULL OR up.cabang.id = :cabangId) " +
            "AND (:roleId IS NULL OR up.role.id = :roleId) " +
            "AND (:status IS NULL OR up.status = :status) " +
            "AND (:search IS NULL OR u.nama LIKE :search OR u.email LIKE :search) " +
            "AND (:excludeRoleName IS NULL OR LOWER(up.role.name) != :excludeRoleName)")
    Page<UserPerusahaan> findAllWithFilter(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("roleId") Long roleId,
            @Param("status") String status,
            @Param("search") String search,
            @Param("excludeRoleName") String excludeRoleName,
            Pageable pageable);
}
