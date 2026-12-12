package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TransaksiBarang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransaksiBarangRepository extends JpaRepository<TransaksiBarang, Long> {

    List<TransaksiBarang> findByKendaraan_IdAndBarang_IdAndStatusReminderAndPerusahaan_IdAndCabang_Id(
            Long kendaraanId, Long barangId, String statusReminder, Long perusahaanId, Long cabangId);

    @Query("SELECT tb FROM TransaksiBarang tb JOIN tb.transaksi t " +
            "WHERE tb.perusahaan.id = :perusahaanId " +
            "AND (:cabangId IS NULL OR tb.cabang.id = :cabangId) " +
            "AND (:barangId IS NULL OR tb.barang.id = :barangId) " +
            "AND (:transaksiId IS NULL OR t.id = :transaksiId) " +
            "AND (CAST(:search AS string) IS NULL OR LOWER(tb.kodeBarang) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))) " +
            "AND (CAST(:startDate AS timestamp) IS NULL OR t.tanggalServis >= :startDate) " +
            "AND (CAST(:endDate AS timestamp) IS NULL OR t.tanggalServis <= :endDate)")
    Page<TransaksiBarang> findAllWithFilter(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("barangId") Long barangId,
            @Param("transaksiId") Long transaksiId,
            @Param("search") String search,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
}
