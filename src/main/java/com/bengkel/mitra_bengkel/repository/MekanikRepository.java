package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Mekanik;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MekanikRepository extends JpaRepository<Mekanik, Long> {

    Optional<Mekanik> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    Optional<Mekanik> findByUserId(Long userId);

    @Query(value = "SELECT MAX(CAST(SUBSTRING(kode_mekanik, 3) AS INTEGER)) " +
                   "FROM mekanik WHERE perusahaan_id = :perusahaanId", nativeQuery = true)
    Long findMaxKodeMekanikNumberByPerusahaanId(@Param("perusahaanId") Long perusahaanId);

    /**
     * Mekanik yang ditempatkan (mekanik_cabang aktif) pada sebuah cabang DAN
     * masih punya keanggotaan tenant aktif (user_perusahaan status '1').
     */
    @Query("SELECT m FROM Mekanik m JOIN m.user u WHERE m.perusahaan.id = :perusahaanId " +
           "AND EXISTS (SELECT 1 FROM MekanikCabang mc WHERE mc.mekanik = m " +
           "AND mc.cabang.id = :cabangId AND mc.status = '1') " +
           "AND EXISTS (SELECT 1 FROM UserPerusahaan up WHERE up.user = u " +
           "AND up.perusahaan.id = :perusahaanId AND up.status = '1') " +
           "ORDER BY u.nama ASC")
    List<Mekanik> findAktifByCabang(@Param("perusahaanId") Long perusahaanId,
                                    @Param("cabangId") Long cabangId);
}
