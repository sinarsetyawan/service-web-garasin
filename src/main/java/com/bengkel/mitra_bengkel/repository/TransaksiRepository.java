package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanAggregation;
import com.bengkel.mitra_bengkel.entity.Transaksi;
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
public interface TransaksiRepository extends JpaRepository<Transaksi, Long> {

        @Query("SELECT t FROM Transaksi t " +
                        "LEFT JOIN t.pelanggan p " +
                        "WHERE t.perusahaan.id = :perusahaanId " +
                        "AND (:cabangId IS NULL OR t.cabang.id = :cabangId) " +
                        "AND (:search IS NULL OR LOWER(t.kodeTransaksi) LIKE :search " +
                        "     OR LOWER(p.nama) LIKE :search) " +
                        "AND (:statusServis IS NULL OR t.statusServis = :statusServis) " +
                        "AND (:statusPembayaran IS NULL OR t.statusPembayaran = :statusPembayaran) " +
                        "AND (CAST(:startDate AS timestamp) IS NULL OR t.createdAt >= :startDate) " +
                        "AND (CAST(:endDate AS timestamp) IS NULL OR t.createdAt <= :endDate)")
        Page<Transaksi> findAllWithPagination(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId,
                        @Param("search") String search,
                        @Param("statusServis") String statusServis,
                        @Param("statusPembayaran") String statusPembayaran,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate,
                        Pageable pageable);

        Optional<Transaksi> findByKodeTransaksiAndPerusahaanId(String kodeTransaksi, Long perusahaanId);

        List<Transaksi> findTop10ByPerusahaanIdAndPelangganIdOrderByCreatedAtDesc(Long perusahaanId,
                        Integer pelangganId);

        @Query("SELECT t FROM Transaksi t " +
                        "WHERE t.perusahaan.id = :perusahaanId " +
                        "AND t.pelanggan.id = :pelangganId " +
                        "AND (:search IS NULL OR t.kodeTransaksi LIKE :search) " +
                        "AND (CAST(:startDate AS timestamp) IS NULL OR t.createdAt >= :startDate) " +
                        "AND (CAST(:endDate AS timestamp) IS NULL OR t.createdAt <= :endDate)")
        Page<Transaksi> findHistoriByPelangganWithPagination(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("pelangganId") Integer pelangganId,
                        @Param("search") String search,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate,
                        Pageable pageable);

        Optional<Transaksi> findByIdAndPerusahaanIdAndPelangganId(Long id, Long perusahaanId, Integer pelangganId);

        @Query("SELECT COUNT(t) FROM Transaksi t WHERE t.perusahaan.id = :perusahaanId AND t.statusPembayaran = 'lunas' AND t.createdAt >= :startDate AND t.createdAt < :endDate")
        long countLunasByPerusahaanAndDateRange(@Param("perusahaanId") Long perusahaanId,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate);

        @Query("SELECT COALESCE(SUM(t.feePlatform), 0) FROM Transaksi t WHERE t.perusahaan.id = :perusahaanId AND t.statusPembayaran = 'lunas' AND t.createdAt >= :startDate AND t.createdAt < :endDate")
        java.math.BigDecimal sumFeePlatformLunasByPerusahaanAndDateRange(@Param("perusahaanId") Long perusahaanId,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate);

        @Query("SELECT new com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanAggregation(" +
                        "t.cabang.id, t.statusPembayaran, COUNT(t), " +
                        "COALESCE(SUM(t.finalTotalBiaya), 0), COALESCE(SUM(t.feePlatform), 0)) " +
                        "FROM Transaksi t WHERE t.perusahaan.id = :perusahaanId " +
                        "AND t.statusServis <> 'draft' " +
                        "AND t.statusPembayaran = 'lunas' " +
                        "AND t.createdAt >= :startDate AND t.createdAt < :endDate " +
                        "GROUP BY t.cabang.id, t.statusPembayaran")
        List<TagihanAggregation> aggregateByCabangAndStatusPembayaran(@Param("perusahaanId") Long perusahaanId,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate);

        @Query("SELECT t.statusPembayaran, COUNT(t), " +
                        "COALESCE(SUM(COALESCE(t.finalTotalBiaya, t.totalBiaya)), 0) " +
                        "FROM Transaksi t " +
                        "WHERE t.perusahaan.id = :perusahaanId AND t.cabang.id = :cabangId " +
                        "  AND t.createdAt >= :start AND t.createdAt < :end " +
                        "  AND t.statusPembayaran IN ('belum_lunas', 'lunas') " +
                        "GROUP BY t.statusPembayaran")
        List<Object[]> aggregateTodayServisByPembayaran(@Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId,
                        @Param("start") java.time.LocalDateTime start,
                        @Param("end") java.time.LocalDateTime end);

        @Query("SELECT COUNT(t) FROM Transaksi t " +
                        "WHERE t.kendaraan.daftarKendaraan.id = :daftarKendaraanId " +
                        "AND t.perusahaan.id = :perusahaanId")
        long countByDaftarKendaraanId(@Param("daftarKendaraanId") Long daftarKendaraanId,
                        @Param("perusahaanId") Long perusahaanId);
}
