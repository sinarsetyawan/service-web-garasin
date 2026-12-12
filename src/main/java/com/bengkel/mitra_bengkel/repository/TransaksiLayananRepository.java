package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TransaksiLayanan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TransaksiLayananRepository extends JpaRepository<TransaksiLayanan, Long> {
    boolean existsByLayananId(Long layananId);
    boolean existsByMekanikId(Long mekanikId);

    @Query("SELECT tl FROM TransaksiLayanan tl " +
           "WHERE tl.perusahaan.id = :perusahaanId " +
           "AND (:cabangId IS NULL OR tl.cabang.id = :cabangId) " +
           "AND (:manualOnly = FALSE OR tl.layanan IS NULL)")
    Page<TransaksiLayanan> findHistory(@Param("perusahaanId") Long perusahaanId,
                                       @Param("cabangId") Long cabangId,
                                       @Param("manualOnly") boolean manualOnly,
                                       Pageable pageable);

    @Query("SELECT tl FROM TransaksiLayanan tl " +
           "WHERE tl.perusahaan.id = :perusahaanId " +
           "AND (:cabangId IS NULL OR tl.cabang.id = :cabangId) " +
           "AND LOWER(tl.namaLayananSnapshot) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "AND (:manualOnly = FALSE OR tl.layanan IS NULL)")
    Page<TransaksiLayanan> searchHistory(@Param("perusahaanId") Long perusahaanId,
                                         @Param("cabangId") Long cabangId,
                                         @Param("search") String search,
                                         @Param("manualOnly") boolean manualOnly,
                                         Pageable pageable);
}
