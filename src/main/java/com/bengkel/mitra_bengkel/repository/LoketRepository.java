package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Loket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoketRepository extends JpaRepository<Loket, Long> {

    @Query("SELECT l FROM Loket l WHERE l.perusahaan.id = :perusahaanId " +
            "AND (:cabangId IS NULL OR l.cabang.id = :cabangId) " +
            "AND (:status IS NULL OR l.status = :status)")
    Page<Loket> findAllByPerusahaanIdWithOptionalFilter(@Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("status") String status,
            Pageable pageable);

    @Query("SELECT l FROM Loket l WHERE l.perusahaan.id = :perusahaanId " +
            "AND (:cabangId IS NULL OR l.cabang.id = :cabangId) " +
            "AND (:status IS NULL OR l.status = :status) " +
            "AND (CAST(l.nomorLoket AS string) LIKE CONCAT('%', :search, '%') " +
            "     OR LOWER(l.cabang.namaCabang) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Loket> findAllByPerusahaanIdWithSearch(@Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable);

    @Query("SELECT l FROM Loket l WHERE l.id = :id AND l.perusahaan.id = :perusahaanId")
    Optional<Loket> findByIdAndPerusahaanId(@Param("id") Long id, @Param("perusahaanId") Long perusahaanId);

    boolean existsByCabang_IdAndNomorLoket(Long cabangId, Integer nomorLoket);

    boolean existsByCabang_IdAndNomorLoketAndIdNot(Long cabangId, Integer nomorLoket, Long id);

    @Query("SELECT l FROM Loket l WHERE l.cabang.id = :cabangId AND l.perusahaan.id = :perusahaanId " +
            "AND l.status = '1' ORDER BY l.nomorLoket ASC")
    List<Loket> findAktifByCabang(@Param("cabangId") Long cabangId, @Param("perusahaanId") Long perusahaanId);
}
