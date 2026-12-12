package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Layanan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LayananRepository extends JpaRepository<Layanan, Long> {

    Optional<Layanan> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    boolean existsByNamaLayananIgnoreCaseAndPerusahaanId(String namaLayanan, Long perusahaanId);

    // Cabang-scoped: filter status mengacu layanan_cabang.status
    @Query("SELECT l FROM Layanan l WHERE l.perusahaan.id = :perusahaanId "
            + "AND EXISTS (SELECT 1 FROM LayananCabang lc WHERE lc.layanan = l AND lc.cabang.id = :cabangId "
            + "AND (:status IS NULL OR lc.status = :status))")
    Page<Layanan> findAllByPerusahaanIdAndCabangIdAndStatus(@Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId, @Param("status") String status, Pageable pageable);

    @Query("SELECT l FROM Layanan l WHERE l.perusahaan.id = :perusahaanId "
            + "AND EXISTS (SELECT 1 FROM LayananCabang lc WHERE lc.layanan = l AND lc.cabang.id = :cabangId "
            + "AND (:status IS NULL OR lc.status = :status)) "
            + "AND (LOWER(l.namaLayanan) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(l.kodeLayanan) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Layanan> searchByKeywordAndTenantAndCabangAndStatus(@Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId, @Param("status") String status, Pageable pageable);

    // Master lintas cabang: filter status_layanan master
    @Query("SELECT l FROM Layanan l WHERE l.perusahaan.id = :perusahaanId "
            + "AND (:status IS NULL OR l.statusLayanan = :status)")
    Page<Layanan> findAllMasterByPerusahaanIdAndStatus(@Param("perusahaanId") Long perusahaanId,
            @Param("status") String status, Pageable pageable);

    @Query("SELECT l FROM Layanan l WHERE l.perusahaan.id = :perusahaanId "
            + "AND (LOWER(l.namaLayanan) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(l.kodeLayanan) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "AND (:status IS NULL OR l.statusLayanan = :status)")
    Page<Layanan> searchMasterByKeywordAndPerusahaanIdAndStatus(@Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status, Pageable pageable);
}
