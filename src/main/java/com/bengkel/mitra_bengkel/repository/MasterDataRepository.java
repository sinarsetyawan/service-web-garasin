package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.MasterData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MasterDataRepository extends JpaRepository<MasterData, Long> {

    /**
     * Find all master data by key
     */
    @Query("SELECT m FROM MasterData m WHERE m.key = :key ORDER BY m.value ASC")
    List<MasterData> findByKey(@Param("key") String key);

    /**
     * Find all active master data by key
     */
    @Query("SELECT m FROM MasterData m WHERE m.key = :key AND m.isActive = 1 ORDER BY m.value ASC")
    List<MasterData> findByKeyAndIsActive(@Param("key") String key);

    /**
     * Find all distinct keys
     */
    @Query("SELECT DISTINCT m.key FROM MasterData m ORDER BY m.key ASC")
    List<String> findDistinctKeys();

    // Mengambil semua master data yang aktif
    @Query("SELECT m FROM MasterData m WHERE m.isActive = 1 ORDER BY m.key, m.value")
    List<MasterData> findAllActive();

    // Mengecek apakah key ada
    @Query("SELECT COUNT(m) > 0 FROM MasterData m WHERE m.key = :key")
    boolean existsByKey(@Param("key") String key);

    /**
     * Check if key-value combination exists
     */
    boolean existsByKeyAndValue(String key, String value);

    Optional<MasterData> findFirstByPerusahaanIdAndKey(Long perusahaanId, String key);

    Optional<MasterData> findFirstByPerusahaanIdIsNullAndKey(String key);

    Optional<MasterData> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    @Query("SELECT m FROM MasterData m WHERE " +
            "(:key IS NULL OR m.key = :key) " +
            "AND (:search IS NULL OR m.value LIKE :search) " +
            "AND (:status IS NULL OR m.isActive = :status)")
    Page<MasterData> findAllWithFilter(
            @Param("perusahaanId") Long perusahaanId,
            @Param("key") String key,
            @Param("search") String search,
            @Param("status") Integer status,
            Pageable pageable);

    @Query("SELECT DISTINCT m.key FROM MasterData m WHERE m.perusahaan.id = :perusahaanId ORDER BY m.key")
    List<String> findDistinctKeysByPerusahaanId(@Param("perusahaanId") Long perusahaanId);
}
