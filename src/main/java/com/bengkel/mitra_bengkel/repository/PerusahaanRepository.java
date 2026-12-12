package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Perusahaan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PerusahaanRepository extends JpaRepository<Perusahaan, Long> {

    @Query("SELECT p FROM Perusahaan p WHERE " +
            "(LOWER(p.namaPerusahaan) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "p.telepon LIKE CONCAT('%', :search, '%'))")
    Page<Perusahaan> searchAll(@Param("search") String search, Pageable pageable);

    @Query("SELECT p FROM Perusahaan p WHERE " +
            "(LOWER(p.namaPerusahaan) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "p.telepon LIKE CONCAT('%', :keyword, '%'))")
    List<Perusahaan> searchByKeyword(@Param("keyword") String keyword);

    List<Perusahaan> findByStatusPlatformNot(String statusPlatform);

    boolean existsByNamaPerusahaanIgnoreCase(String namaPerusahaan);

    boolean existsByNamaPerusahaanIgnoreCaseAndIdNot(String namaPerusahaan, Long id);

    @Query(value = "SELECT COALESCE(MAX(CAST(kode_langganan AS INTEGER)), 0) FROM perusahaan WHERE kode_langganan ~ '^[0-9]+$'", nativeQuery = true)
    Integer findMaxKodeLanggananCounter();
}
