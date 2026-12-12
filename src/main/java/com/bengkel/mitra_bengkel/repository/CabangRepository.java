package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Cabang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CabangRepository extends JpaRepository<Cabang, Long> {

        @Query("SELECT c FROM Cabang c WHERE c.perusahaan.id = :perusahaanId AND c.status = '1'")
        List<Cabang> findByPerusahaanId(@Param("perusahaanId") Long perusahaanId);

        @Query(value = "SELECT c FROM Cabang c WHERE c.perusahaan.id = :perusahaanId AND c.status = '1'", countQuery = "SELECT COUNT(c) FROM Cabang c WHERE c.perusahaan.id = :perusahaanId AND c.status = '1'")
        Page<Cabang> findByPerusahaanId(@Param("perusahaanId") Long perusahaanId, Pageable pageable);

        @Query("SELECT c FROM Cabang c WHERE c.perusahaan.id = :perusahaanId " +
                        "AND (:status IS NULL OR c.status = :status)")
        Page<Cabang> findAllByPerusahaanIdWithOptionalStatus(@Param("perusahaanId") Long perusahaanId,
                        @Param("status") String status,
                        Pageable pageable);

        @Query("SELECT c FROM Cabang c WHERE c.perusahaan.id = :perusahaanId AND " +
                        "(LOWER(c.namaCabang) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                        "LOWER(c.kodeCabang) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                        "c.telepon LIKE CONCAT('%', :search, '%')) " +
                        "AND (:status IS NULL OR c.status = :status)")
        Page<Cabang> findAllByPerusahaanIdAndSearchWithOptionalStatus(@Param("perusahaanId") Long perusahaanId,
                        @Param("search") String search,
                        @Param("status") String status,
                        Pageable pageable);

        @Query("SELECT c FROM Cabang c WHERE c.id = :id AND c.perusahaan.id = :perusahaanId AND c.status = '1'")
        Optional<Cabang> findByIdAndPerusahaanId(@Param("id") Long id, @Param("perusahaanId") Long perusahaanId);

        // Tanpa filter status — dipakai untuk update/reaktivasi cabang yang mungkin
        // sedang non-aktif (status '0'), yang tidak akan ketemu oleh finder di atas.
        @Query("SELECT c FROM Cabang c WHERE c.id = :id AND c.perusahaan.id = :perusahaanId")
        Optional<Cabang> findByIdAndPerusahaanIdAnyStatus(@Param("id") Long id, @Param("perusahaanId") Long perusahaanId);

        boolean existsByKodeCabang(String kodeCabang);

        boolean existsByKodeCabangAndIdNot(String kodeCabang, Long id);

        @Query("SELECT MAX(c.nomorUrut) FROM Cabang c WHERE c.perusahaan.id = :perusahaanId")
        Integer findMaxNomorUrutByPerusahaanId(@Param("perusahaanId") Long perusahaanId);

        @Query("SELECT c FROM Cabang c WHERE c.perusahaan.id = :perusahaanId AND c.status = '1' AND " +
                        "(LOWER(c.namaCabang) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(c.kodeCabang) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "c.telepon LIKE CONCAT('%', :keyword, '%'))")
        List<Cabang> searchByPerusahaanIdAndKeyword(@Param("perusahaanId") Long perusahaanId,
                        @Param("keyword") String keyword);
}
