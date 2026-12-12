package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.KategoriBarang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KategoriBarangRepository extends JpaRepository<KategoriBarang, Long> {
    Optional<KategoriBarang> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    @Query("SELECT k FROM KategoriBarang k WHERE k.perusahaan.id = :perusahaanId " +
           "AND (:search IS NULL OR LOWER(k.nama) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:status IS NULL OR k.status = :status)")
    Page<KategoriBarang> searchByKeywordAndTenantAndStatus(
            @Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            Pageable pageable);

    @Query("SELECT k FROM KategoriBarang k WHERE k.perusahaan.id = :perusahaanId " +
           "AND (:status IS NULL OR k.status = :status)")
    Page<KategoriBarang> findAllByPerusahaanIdAndStatus(
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            Pageable pageable);
}
