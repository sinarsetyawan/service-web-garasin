package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.MutasiKas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MutasiKasRepository extends JpaRepository<MutasiKas, Long> {

    /** Mutasi aktif yang berasal dari sebuah pembayaran (untuk void/reversal). */
    @Query("SELECT m FROM MutasiKas m WHERE m.pembayaranDetailId IN :detailIds AND m.status = 'ACTIVE'")
    List<MutasiKas> findActiveByPembayaranDetailIds(@Param("detailIds") List<Long> detailIds);

    @Query("SELECT m FROM MutasiKas m "
            + "LEFT JOIN FETCH m.akunKas "
            + "LEFT JOIN FETCH m.kategoriKas "
            + "LEFT JOIN FETCH m.createdByUser "
            + "WHERE m.perusahaan.id = :perusahaanId "
            + "AND (:akunKasId IS NULL OR m.akunKasId = :akunKasId) "
            + "AND (:kategoriKasId IS NULL OR m.kategoriKasId = :kategoriKasId) "
            + "AND (:arah IS NULL OR m.arah = :arah) "
            + "AND (:referensiTipe IS NULL OR m.referensiTipe = :referensiTipe) "
            + "AND (:status IS NULL OR m.status = :status) "
            + "AND (CAST(:startDate AS timestamp) IS NULL OR m.tanggal >= :startDate) "
            + "AND (CAST(:endDate AS timestamp) IS NULL OR m.tanggal <= :endDate)")
    Page<MutasiKas> findAllByFilter(@Param("perusahaanId") Long perusahaanId,
            @Param("akunKasId") Long akunKasId,
            @Param("kategoriKasId") Long kategoriKasId,
            @Param("arah") String arah,
            @Param("referensiTipe") String referensiTipe,
            @Param("status") String status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    /**
     * Total nominal per arah untuk ringkasan arus kas. Selain baris ACTIVE, baris
     * REVERSED milik pembatalan angsuran (referensiTipe CICILAN_HUTANG) juga dihitung
     * agar pembelian tempo yang dibatalkan menampilkan pengeluaran asli DAN pemasukan
     * pembaliknya (net nol) — keduanya tetap tercatat. Void tipe lain tetap ACTIVE-only.
     */
    @Query("SELECT COALESCE(SUM(m.nominal), 0) FROM MutasiKas m WHERE m.perusahaan.id = :perusahaanId "
            + "AND (m.status = 'ACTIVE' OR (m.status = 'REVERSED' AND m.referensiTipe = 'CICILAN_HUTANG')) "
            + "AND m.arah = :arah "
            + "AND (CAST(:startDate AS timestamp) IS NULL OR m.tanggal >= :startDate) "
            + "AND (CAST(:endDate AS timestamp) IS NULL OR m.tanggal <= :endDate)")
    java.math.BigDecimal sumNominalByArah(@Param("perusahaanId") Long perusahaanId,
            @Param("arah") String arah,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
