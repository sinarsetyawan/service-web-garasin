package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PelangganPerusahaan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PelangganPerusahaanRepository extends JpaRepository<PelangganPerusahaan, Long> {

    // Keanggotaan satu pelanggan pada satu perusahaan (cek duplikat & validasi akses)
    Optional<PelangganPerusahaan> findByPelangganIdAndPerusahaanId(Integer pelangganId, Long perusahaanId);

    boolean existsByPelangganIdAndPerusahaanId(Integer pelangganId, Long perusahaanId);

    // Batch-fetch keanggotaan untuk satu halaman pelanggan (enrich membership_status, hindari N+1)
    @Query("SELECT pp FROM PelangganPerusahaan pp WHERE pp.perusahaan.id = :perusahaanId AND pp.pelanggan.id IN :pelangganIds")
    List<PelangganPerusahaan> findByPerusahaanIdAndPelangganIds(@Param("perusahaanId") Long perusahaanId,
            @Param("pelangganIds") List<Integer> pelangganIds);
}
