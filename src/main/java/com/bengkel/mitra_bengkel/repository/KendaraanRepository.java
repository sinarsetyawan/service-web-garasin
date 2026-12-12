package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Kendaraan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KendaraanRepository extends JpaRepository<Kendaraan, Long> {

    Optional<Kendaraan> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    Optional<Kendaraan> findByIdAndPelangganId(Long id, Integer pelangganId);

    Optional<Kendaraan> findByIdAndPelangganIdAndPerusahaanId(Long id, Integer pelangganId, Long perusahaanId);

    List<Kendaraan> findAllByPelangganIdAndPerusahaanId(Integer pelangganId, Long perusahaanId);

    @Modifying
    @Query("UPDATE Kendaraan k SET k.daftarKendaraan = null WHERE k.daftarKendaraan.id = :daftarKendaraanId")
    void clearDaftarKendaraanReference(@Param("daftarKendaraanId") Long daftarKendaraanId);
}
