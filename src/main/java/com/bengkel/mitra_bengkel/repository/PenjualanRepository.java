package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanAggregation;
import com.bengkel.mitra_bengkel.entity.Penjualan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PenjualanRepository extends JpaRepository<Penjualan, Long> {

    @Query("SELECT p FROM Penjualan p WHERE p.perusahaan.id = :perusahaanId " +
            "AND (:cabangId IS NULL OR p.cabang.id = :cabangId) " +
            "AND (:search IS NULL OR LOWER(p.noFaktur) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:status IS NULL OR p.statusPembayaran = :status) " +
            "AND (CAST(p.createdAt AS date) >= COALESCE(:startDate, CAST(p.createdAt AS date))) " +
            "AND (CAST(p.createdAt AS date) <= COALESCE(:endDate, CAST(p.createdAt AS date)))")
    Page<Penjualan> findAllWithPagination(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("search") String search,
            @Param("status") String status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    @Query("SELECT COUNT(p) FROM Penjualan p WHERE p.perusahaan.id = :perusahaanId AND p.statusPembayaran = 'lunas' AND p.createdAt >= :startDate AND p.createdAt < :endDate")
    long countLunasByPerusahaanAndDateRange(@Param("perusahaanId") Long perusahaanId,
            @Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT COALESCE(SUM(p.feePlatform), 0) FROM Penjualan p WHERE p.perusahaan.id = :perusahaanId AND p.statusPembayaran = 'lunas' AND p.createdAt >= :startDate AND p.createdAt < :endDate")
    java.math.BigDecimal sumFeePlatformLunasByPerusahaanAndDateRange(@Param("perusahaanId") Long perusahaanId,
            @Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT new com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanAggregation(" +
            "p.cabang.id, p.statusPembayaran, COUNT(p), " +
            "COALESCE(SUM(p.finalTotal), 0), COALESCE(SUM(p.feePlatform), 0)) " +
            "FROM Penjualan p WHERE p.perusahaan.id = :perusahaanId " +
            "AND p.statusPembayaran = 'lunas' " +
            "AND p.createdAt >= :startDate AND p.createdAt < :endDate " +
            "GROUP BY p.cabang.id, p.statusPembayaran")
    List<TagihanAggregation> aggregateByCabangAndStatusPembayaran(@Param("perusahaanId") Long perusahaanId,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT COUNT(p), COALESCE(SUM(p.finalTotal), 0) FROM Penjualan p " +
            "WHERE p.perusahaan.id = :perusahaanId AND p.cabang.id = :cabangId " +
            "  AND p.createdAt >= :start AND p.createdAt < :end " +
            "  AND LOWER(p.statusPembayaran) = 'lunas'")
    Object[] aggregateTodayLunas(@Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("start") java.time.LocalDateTime start,
            @Param("end") java.time.LocalDateTime end);
}
