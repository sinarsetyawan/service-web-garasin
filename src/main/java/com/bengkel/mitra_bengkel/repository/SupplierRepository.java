package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    @Query("SELECT s FROM Supplier s WHERE s.perusahaan.id = :perusahaanId AND (:status IS NULL OR s.status = :status) AND (CAST(:startDate AS timestamp) IS NULL OR s.createdAt >= :startDate) AND (CAST(:endDate AS timestamp) IS NULL OR s.createdAt <= :endDate)")
    Page<Supplier> findAllByPerusahaanIdAndStatus(@Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    @Query("SELECT s FROM Supplier s WHERE s.perusahaan.id = :perusahaanId AND (LOWER(s.namaSupplier) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.noHp) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.namaKontak) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.kodeSupplier) LIKE LOWER(CONCAT('%', :search, '%'))) AND (:status IS NULL OR s.status = :status) AND (CAST(:startDate AS timestamp) IS NULL OR s.createdAt >= :startDate) AND (CAST(:endDate AS timestamp) IS NULL OR s.createdAt <= :endDate)")
    Page<Supplier> searchByKeywordAndTenantAndStatus(@Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    Optional<Supplier> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    @Query("SELECT MAX(s.nomorUrut) FROM Supplier s WHERE s.perusahaan.id = :perusahaanId AND s.cabang.id = :cabangId")
    Integer findMaxNomorUrutByPerusahaanIdAndCabangId(@Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId);

    @Query("SELECT MAX(s.nomorUrut) FROM Supplier s WHERE s.perusahaan.id = :perusahaanId AND s.cabang IS NULL")
    Integer findMaxNomorUrutByPerusahaanIdAndCabangIsNull(@Param("perusahaanId") Long perusahaanId);

    @Query("SELECT s FROM Supplier s WHERE s.perusahaan.id = :perusahaanId AND s.kodeSupplier = :kodeSupplier")
    Optional<Supplier> findByPerusahaanIdAndKodeSupplier(@Param("perusahaanId") Long perusahaanId,
            @Param("kodeSupplier") String kodeSupplier);
}
