package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Antrian;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AntrianRepository extends JpaRepository<Antrian, Long> {

    @Query("SELECT MAX(a.nomorAntrian) FROM Antrian a " +
           "WHERE a.perusahaan.id = :perusahaanId " +
           "AND a.cabang.id = :cabangId " +
           "AND a.tanggalAntrian >= :startOfDay " +
           "AND a.tanggalAntrian <= :endOfDay")
    String findMaxNomorAntrianByDate(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    @Query("SELECT a FROM Antrian a " +
           "JOIN a.pelanggan p " +
           "WHERE a.perusahaan.id = :perusahaanId " +
           "AND (:cabangId IS NULL OR a.cabang.id = :cabangId) " +
           "AND (:search IS NULL OR p.nama LIKE :search OR a.nomorAntrian LIKE :search) " +
           "AND (:status IS NULL OR a.statusAntrian = :status) " +
           "AND (CAST(:startDate AS timestamp) IS NULL OR a.tanggalAntrian >= :startDate) " +
           "AND (CAST(:endDate AS timestamp) IS NULL OR a.tanggalAntrian <= :endDate)")
    Page<Antrian> findAllWithFilter(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("search") String search,
            @Param("status") String status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    Optional<Antrian> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    /** Antrian yang sedang dilayani (CALLING / ON_PROGRESS) hari tersebut */
    @Query("SELECT a FROM Antrian a " +
           "WHERE a.perusahaan.id = :perusahaanId " +
           "AND (:cabangId IS NULL OR a.cabang.id = :cabangId) " +
           "AND a.tanggalAntrian >= :startOfDay AND a.tanggalAntrian <= :endOfDay " +
           "AND a.statusAntrian IN ('CALLING', 'ON_PROGRESS') " +
           "ORDER BY a.nomorAntrian ASC")
    List<Antrian> findCurrentlyServing(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    /** Hitung jumlah antrian dengan nomor lebih kecil yang masih aktif (di depan saya) */
    @Query("SELECT COUNT(a) FROM Antrian a " +
           "WHERE a.perusahaan.id = :perusahaanId " +
           "AND (:cabangId IS NULL OR a.cabang.id = :cabangId) " +
           "AND a.tanggalAntrian >= :startOfDay AND a.tanggalAntrian <= :endOfDay " +
           "AND a.statusAntrian IN ('WAITING', 'CALLING', 'ON_PROGRESS') " +
           "AND a.nomorAntrian < :nomorAntrian")
    long countAhead(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("nomorAntrian") String nomorAntrian,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    /** Total antrian aktif hari ini (bukan DONE/SKIPPED/CANCEL) */
    @Query("SELECT COUNT(a) FROM Antrian a " +
           "WHERE a.perusahaan.id = :perusahaanId " +
           "AND (:cabangId IS NULL OR a.cabang.id = :cabangId) " +
           "AND a.tanggalAntrian >= :startOfDay AND a.tanggalAntrian <= :endOfDay " +
           "AND a.statusAntrian NOT IN ('DONE', 'SKIPPED', 'CANCEL')")
    long countActiveByDate(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    @Query("SELECT COUNT(a) FROM Antrian a " +
           "WHERE a.perusahaan.id = :perusahaanId AND a.cabang.id = :cabangId " +
           "  AND a.tanggalAntrian >= :start AND a.tanggalAntrian < :end " +
           "  AND a.statusAntrian = :status")
    long countByStatusAndDate(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("status") String status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /** Antrian stale (tanggal sebelum cutoff) yang belum selesai — untuk auto-cancel scheduler */
    @Query("SELECT a FROM Antrian a WHERE a.tanggalAntrian < :cutoff " +
           "AND a.statusAntrian IN :statuses")
    List<Antrian> findStaleForAutoCancel(
            @Param("cutoff") LocalDateTime cutoff,
            @Param("statuses") List<String> statuses);
}
