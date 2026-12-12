package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.StokLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StokLogRepository extends JpaRepository<StokLog, Long> {

        List<StokLog> findByBarangIdAndPerusahaanIdAndCabangIdOrderByCreatedAtDesc(Long barangId, Long perusahaanId,
                        Long cabangId);

        long countByBarangIdAndReferensiTipeNot(Long barangId, String referensiTipe);

        long countByBarangIdAndReferensiTipeNotIn(Long barangId, Collection<String> referensiTipe);

        @Modifying
        @Query("DELETE FROM StokLog s WHERE s.barang.id = :barangId")
        void deleteByBarangId(@Param("barangId") Long barangId);

        List<StokLog> findByPerusahaanIdAndCabangIdOrderByCreatedAtDesc(Long perusahaanId, Long cabangId);

        @Query("SELECT s FROM StokLog s LEFT JOIN FETCH s.createdByUser WHERE s.perusahaan.id = :perusahaanId " +
                        "AND (:cabangId IS NULL OR s.cabang.id = :cabangId) " +
                        "AND (:kodeBarang IS NULL OR s.barang.kodeBarang = :kodeBarang) " +
                        "AND (:tipe IS NULL OR s.tipe = :tipe) " +
                        "AND (:referensiTipe IS NULL OR s.referensiTipe = :referensiTipe) " +
                        "AND (CAST(:startDate AS timestamp) IS NULL OR s.createdAt >= :startDate) " +
                        "AND (CAST(:endDate AS timestamp) IS NULL OR s.createdAt <= :endDate)")
        Page<StokLog> findAllWithFilter(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId,
                        @Param("kodeBarang") String kodeBarang,
                        @Param("tipe") String tipe,
                        @Param("referensiTipe") String referensiTipe,
                        @Param("startDate") LocalDateTime startDate,
                        @Param("endDate") LocalDateTime endDate,
                        Pageable pageable);

        Optional<StokLog> findByIdAndPerusahaanId(Long id, Long perusahaanId);
}
