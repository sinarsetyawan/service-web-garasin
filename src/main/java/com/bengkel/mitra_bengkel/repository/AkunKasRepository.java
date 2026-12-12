package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.AkunKas;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AkunKasRepository extends JpaRepository<AkunKas, Long> {

    Optional<AkunKas> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    /** Locked fetch untuk perhitungan saldo (pessimistic write). Dipanggil dari @Transactional engine. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AkunKas a WHERE a.id = :id AND a.perusahaan.id = :perusahaanId")
    Optional<AkunKas> findForUpdate(@Param("id") Long id, @Param("perusahaanId") Long perusahaanId);

    boolean existsByPerusahaanIdAndKode(Long perusahaanId, String kode);

    @Query("SELECT a FROM AkunKas a WHERE a.perusahaan.id = :perusahaanId "
            + "AND (:status IS NULL OR a.status = :status) "
            + "AND (:tipe IS NULL OR a.tipe = :tipe) "
            + "AND (:search IS NULL OR LOWER(a.nama) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')) OR LOWER(a.kode) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))")
    Page<AkunKas> findAllByFilter(@Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            @Param("tipe") String tipe,
            @Param("search") String search,
            Pageable pageable);

    @Query("SELECT a FROM AkunKas a WHERE a.perusahaan.id = :perusahaanId AND a.status = '1' AND a.isAktif = true ORDER BY a.tipe, a.nama")
    List<AkunKas> findAktifByPerusahaan(@Param("perusahaanId") Long perusahaanId);

    /**
     * Akun kas default per tipe untuk pemetaan otomatis (mis. metode TUNAI → akun KAS).
     * isDefault=true diprioritaskan, fallback akun aktif pertama (urut nama).
     */
    @Query("SELECT a FROM AkunKas a WHERE a.perusahaan.id = :perusahaanId AND a.tipe = :tipe "
            + "AND a.status = '1' AND a.isAktif = true "
            + "ORDER BY CASE WHEN a.isDefault = true THEN 0 ELSE 1 END, a.nama")
    List<AkunKas> findDefaultByTipe(@Param("perusahaanId") Long perusahaanId,
            @Param("tipe") String tipe, Pageable pageable);
}
