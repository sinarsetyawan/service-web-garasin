package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Retur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReturRepository extends JpaRepository<Retur, Long> {

        Optional<Retur> findByNoFaktur(String noFaktur);

        @Query("SELECT r FROM Retur r " +
                        "WHERE r.perusahaan.id = :perusahaanId " +
                        "AND (:cabangId IS NULL OR r.cabang.id = :cabangId) " +
                        "AND (:search IS NULL OR LOWER(r.noFaktur) LIKE :search " +
                        "     OR LOWER(r.tipeRetur) LIKE :search) " +
                        "AND (:status IS NULL OR LOWER(r.statusRetur) = :status) " +
                        "AND (:tipeRetur IS NULL OR LOWER(r.tipeRetur) = :tipeRetur)")
        Page<Retur> findAllWithPagination(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId,
                        @Param("search") String search,
                        @Param("status") String status,
                        @Param("tipeRetur") String tipeRetur,
                        Pageable pageable);
}
