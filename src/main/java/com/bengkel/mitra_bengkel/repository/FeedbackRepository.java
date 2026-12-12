package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    /**
     * Daftar transaksi_id (ter-grup) yang punya feedback sesuai filter, diurutkan
     * dari feedback terbaru. Dipakai untuk paginasi per transaksi.
     */
    @Query(value = "SELECT f.transaksi.id FROM Feedback f " +
            "WHERE f.perusahaanId = :perusahaanId " +
            "AND (:cabangId IS NULL OR f.cabang.id = :cabangId) " +
            "AND (:status IS NULL OR f.status = :status) " +
            "AND (:kategori IS NULL OR f.kategori = :kategori) " +
            "AND (:search = '' OR LOWER(f.transaksi.kodeTransaksi) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "     OR LOWER(f.pelanggan.nama) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "GROUP BY f.transaksi.id " +
            "ORDER BY MAX(f.createdAt) DESC",
            countQuery = "SELECT COUNT(DISTINCT f.transaksi.id) FROM Feedback f " +
                    "WHERE f.perusahaanId = :perusahaanId " +
                    "AND (:cabangId IS NULL OR f.cabang.id = :cabangId) " +
                    "AND (:status IS NULL OR f.status = :status) " +
                    "AND (:kategori IS NULL OR f.kategori = :kategori) " +
                    "AND (:search = '' OR LOWER(f.transaksi.kodeTransaksi) LIKE LOWER(CONCAT('%', :search, '%')) " +
                    "     OR LOWER(f.pelanggan.nama) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Long> findTransaksiIds(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("status") String status,
            @Param("kategori") String kategori,
            @Param("search") String search,
            Pageable pageable);

    /** Semua baris feedback untuk sekumpulan transaksi (dengan relasi ter-fetch). */
    @Query("SELECT f FROM Feedback f " +
            "JOIN FETCH f.transaksi t " +
            "JOIN FETCH f.pelanggan p " +
            "JOIN FETCH f.cabang c " +
            "WHERE f.perusahaanId = :perusahaanId AND t.id IN :transaksiIds " +
            "ORDER BY f.createdAt DESC")
    List<Feedback> findByTransaksiIds(
            @Param("perusahaanId") Long perusahaanId,
            @Param("transaksiIds") List<Long> transaksiIds);

    List<Feedback> findByTransaksi_IdAndPerusahaanIdOrderByKategoriAsc(Long transaksiId, Long perusahaanId);

    /**
     * Laporan: daftar transaksi_id ter-grup yang cocok filter cabang, rentang tanggal,
     * dan bucket bintang (rata-rata rating per transaksi dibulatkan ke :bintang), diurutkan
     * berdasarkan feedback terbaru/terlama sesuai :asc. Native query karena butuh HAVING pada
     * AVG(rating) dan count-subquery. cabangId/bintang/startDate/endDate NULL = tanpa filter itu.
     * Batas akhir eksklusif: created_at < :endDate (endDate sudah +1 hari dari controller).
     */
    @Query(value =
            "SELECT sub.tid FROM (" +
            "  SELECT f.transaksi_id AS tid, MAX(f.created_at) AS last_at " +
            "  FROM feedback f " +
            "  WHERE f.perusahaan_id = :perusahaanId " +
            "    AND (CAST(:cabangId AS bigint) IS NULL OR f.cabang_id = :cabangId) " +
            "    AND (CAST(:startDate AS timestamp) IS NULL OR f.created_at >= :startDate) " +
            "    AND (CAST(:endDate AS timestamp) IS NULL OR f.created_at < :endDate) " +
            "  GROUP BY f.transaksi_id " +
            "  HAVING (CAST(:bintang AS int) IS NULL OR " +
            "          (AVG(f.rating) >= :bintang - 0.5 AND AVG(f.rating) < :bintang + 0.5)) " +
            ") sub " +
            "ORDER BY CASE WHEN :asc = TRUE THEN sub.last_at END ASC, " +
            "         CASE WHEN :asc = FALSE THEN sub.last_at END DESC",
            countQuery =
            "SELECT COUNT(*) FROM (" +
            "  SELECT f.transaksi_id " +
            "  FROM feedback f " +
            "  WHERE f.perusahaan_id = :perusahaanId " +
            "    AND (CAST(:cabangId AS bigint) IS NULL OR f.cabang_id = :cabangId) " +
            "    AND (CAST(:startDate AS timestamp) IS NULL OR f.created_at >= :startDate) " +
            "    AND (CAST(:endDate AS timestamp) IS NULL OR f.created_at < :endDate) " +
            "  GROUP BY f.transaksi_id " +
            "  HAVING (CAST(:bintang AS int) IS NULL OR " +
            "          (AVG(f.rating) >= :bintang - 0.5 AND AVG(f.rating) < :bintang + 0.5)) " +
            ") sub",
            nativeQuery = true)
    Page<Long> findTransaksiIdsForReport(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("bintang") Integer bintang,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("asc") boolean asc,
            Pageable pageable);

    /**
     * Ringkasan laporan: per bucket bintang (rata-rata rating per transaksi dibulatkan),
     * kembalikan (bucket, jumlah_transaksi, rata_rata_avg_dalam_bucket). Dipetakan ke
     * FeedbackReportSummary di service. Batas akhir eksklusif: created_at < :endDate.
     */
    @Query(value =
            "SELECT CAST(ROUND(sub.avg_rating) AS int) AS bucket, " +
            "       COUNT(*) AS jml, " +
            "       AVG(sub.avg_rating) AS avg_in_bucket " +
            "FROM (" +
            "  SELECT f.transaksi_id, AVG(f.rating) AS avg_rating " +
            "  FROM feedback f " +
            "  WHERE f.perusahaan_id = :perusahaanId " +
            "    AND (CAST(:cabangId AS bigint) IS NULL OR f.cabang_id = :cabangId) " +
            "    AND (CAST(:startDate AS timestamp) IS NULL OR f.created_at >= :startDate) " +
            "    AND (CAST(:endDate AS timestamp) IS NULL OR f.created_at < :endDate) " +
            "  GROUP BY f.transaksi_id " +
            ") sub " +
            "GROUP BY CAST(ROUND(sub.avg_rating) AS int)",
            nativeQuery = true)
    List<Object[]> summarizeReport(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
