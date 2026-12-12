package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Promo;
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
public interface PromoRepository extends JpaRepository<Promo, Long> {

    Optional<Promo> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    Optional<Promo> findByPerusahaanIdAndKode(Long perusahaanId, String kode);

    @Query("SELECT p FROM Promo p WHERE p.perusahaan.id = :perusahaanId " +
           "AND (:search IS NULL OR LOWER(p.nama) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(p.kode) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:status IS NULL OR p.status = :status)")
    Page<Promo> searchByTenant(
            @Param("search") String search,
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            Pageable pageable);

    /**
     * Promo aktif untuk evaluasi: status aktif, dalam periode, dan masih punya kuota
     * (kuota null = tak terbatas). Cabang null pada promo = berlaku untuk semua cabang.
     */
    @Query("SELECT DISTINCT p FROM Promo p " +
           "LEFT JOIN FETCH p.targets " +
           "WHERE p.perusahaan.id = :perusahaanId " +
           "AND p.status = '1' " +
           "AND (p.cabang IS NULL OR :cabangId IS NULL OR p.cabang.id = :cabangId) " +
           "AND p.tanggalMulai <= :now AND p.tanggalSelesai >= :now " +
           "AND (p.kuota IS NULL OR p.kuotaTerpakai < p.kuota)")
    List<Promo> findAktif(
            @Param("perusahaanId") Long perusahaanId,
            @Param("cabangId") Long cabangId,
            @Param("now") LocalDateTime now);
}
