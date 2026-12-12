package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Pembelian;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PembelianRepository extends JpaRepository<Pembelian, Long> {

    long countBySupplierId(Long supplierId);

    List<Pembelian> findAllByPerusahaanIdAndCabangId(Long perusahaanId, Long cabangId);

    @Query("SELECT p FROM Pembelian p WHERE p.perusahaan.id = :perusahaanId AND p.cabang.id = :cabangId " +
            "AND (:status IS NULL OR p.statusPembelian = :status) " +
            "AND (CAST(p.createdAt AS date) >= COALESCE(:startDate, CAST(p.createdAt AS date))) " +
            "AND (CAST(p.createdAt AS date) <= COALESCE(:endDate, CAST(p.createdAt AS date)))")
    Page<Pembelian> findAllByPerusahaanIdAndCabangIdAndStatus(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("status") String status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    @Query("SELECT p FROM Pembelian p WHERE p.perusahaan.id = :perusahaanId AND p.cabang.id = :cabangId AND " +
            "(LOWER(p.kodePembelian) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(p.keterangan) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(p.supplier.namaSupplier) LIKE LOWER(CONCAT('%', :search, '%'))) AND "
            +
            "(:status IS NULL OR p.statusPembelian = :status) " +
            "AND (CAST(p.createdAt AS date) >= COALESCE(:startDate, CAST(p.createdAt AS date))) " +
            "AND (CAST(p.createdAt AS date) <= COALESCE(:endDate, CAST(p.createdAt AS date)))")
    Page<Pembelian> searchByKeywordAndTenantAndStatus(
            @Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("status") String status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    Optional<Pembelian> findByIdAndPerusahaanIdAndCabangId(Long id, Long perusahaanId, Long cabangId);

    boolean existsByKodePembelianAndPerusahaanId(String kodePembelian, Long perusahaanId);

    @Query("SELECT COUNT(p), COALESCE(SUM(p.finalTotal), 0) FROM Pembelian p " +
            "WHERE p.perusahaan.id = :perusahaanId AND p.cabang.id = :cabangId " +
            "  AND p.tanggalPembelian >= :start AND p.tanggalPembelian < :end " +
            "  AND p.statusPembelian <> 'batal'")
    Object[] aggregateTodayPembelian(@Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("start") java.time.LocalDateTime start,
            @Param("end") java.time.LocalDateTime end);
}
