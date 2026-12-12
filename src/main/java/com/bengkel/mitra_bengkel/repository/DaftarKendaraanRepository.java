package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.DaftarKendaraan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DaftarKendaraanRepository extends JpaRepository<DaftarKendaraan, Long> {

    Optional<DaftarKendaraan> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    List<DaftarKendaraan> findByPerusahaanId(Long perusahaanId);

    @Query("SELECT d FROM DaftarKendaraan d WHERE d.perusahaan.id = :perusahaanId " +
           "AND (:search IS NULL OR LOWER(d.merk) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(d.tipe) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:status IS NULL OR d.status = :status)")
    Page<DaftarKendaraan> searchByKeywordAndTenant(
            @Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            Pageable pageable);

    @Query("SELECT d FROM DaftarKendaraan d WHERE d.perusahaan.id = :perusahaanId " +
           "AND (:status IS NULL OR d.status = :status)")
    Page<DaftarKendaraan> findAllByPerusahaanId(
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            Pageable pageable);
}
