package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.BarangStok;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BarangStokRepository extends JpaRepository<BarangStok, Long> {

    Optional<BarangStok> findByBarangIdAndCabangId(Long barangId, Long cabangId);

    List<BarangStok> findByBarangIdInAndCabangId(Collection<Long> barangIds, Long cabangId);

    List<BarangStok> findByBarangId(Long barangId);

    boolean existsByBarangIdAndCabangId(Long barangId, Long cabangId);

    void deleteByBarangIdAndCabangId(Long barangId, Long cabangId);

    @Query("SELECT bs FROM BarangStok bs WHERE bs.perusahaanId = :perusahaanId AND bs.cabang.id = :cabangId "
            + "AND bs.status = 'AKTIF' AND bs.stok <= bs.stokMinimum")
    List<BarangStok> findLowStock(@Param("perusahaanId") Long perusahaanId, @Param("cabangId") Long cabangId);
}
