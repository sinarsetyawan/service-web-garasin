package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.KategoriKas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KategoriKasRepository extends JpaRepository<KategoriKas, Long> {

    Optional<KategoriKas> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    Optional<KategoriKas> findByPerusahaanIdAndKode(Long perusahaanId, String kode);

    boolean existsByPerusahaanIdAndKode(Long perusahaanId, String kode);

    @Query("SELECT k FROM KategoriKas k WHERE k.perusahaan.id = :perusahaanId "
            + "AND (:status IS NULL OR k.status = :status) "
            + "AND (:arah IS NULL OR k.arah = :arah) "
            + "AND (:sumber IS NULL OR k.sumber = :sumber) "
            + "AND (:search IS NULL OR LOWER(k.nama) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')) OR LOWER(k.kode) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))")
    Page<KategoriKas> findAllByFilter(@Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            @Param("arah") String arah,
            @Param("sumber") String sumber,
            @Param("search") String search,
            Pageable pageable);

    @Query("SELECT k FROM KategoriKas k WHERE k.perusahaan.id = :perusahaanId AND k.status = '1' AND k.isAktif = true "
            + "AND (:arah IS NULL OR k.arah = :arah) "
            + "AND (:sumber IS NULL OR k.sumber = :sumber) ORDER BY k.nama")
    List<KategoriKas> findAktifByPerusahaan(@Param("perusahaanId") Long perusahaanId,
            @Param("arah") String arah,
            @Param("sumber") String sumber);
}
