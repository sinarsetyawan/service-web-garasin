package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Pelanggan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PelangganRepository extends JpaRepository<Pelanggan, Integer> {

       // ===================================================================
       // Query ter-scope perusahaan: lewat keanggotaan (PelangganPerusahaan)
       // ===================================================================

       // Find all pelanggan yang menjadi anggota aktif sebuah perusahaan
       @Query("SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE pp.perusahaan.id = :perusahaanId AND pp.status = '1'")
       List<Pelanggan> findByPerusahaanId(@Param("perusahaanId") Long perusahaanId);

       // Find pelanggan aktif yang pernah bertransaksi di sebuah cabang
       // (relasi pelanggan-cabang diturunkan dari riwayat Transaksi).
       @Query("SELECT DISTINCT p FROM Pelanggan p JOIN Transaksi t ON t.pelanggan = p " +
                     "WHERE t.cabang.id = :cabangId AND p.status = '1'")
       List<Pelanggan> findActiveByCabangId(@Param("cabangId") Long cabangId);

       // Find pelanggan by perusahaan_id with pagination
       @Query(value = "SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE pp.perusahaan.id = :perusahaanId AND pp.status = '1'", countQuery = "SELECT COUNT(p) FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p WHERE pp.perusahaan.id = :perusahaanId AND pp.status = '1'")
       Page<Pelanggan> findByPerusahaanId(@Param("perusahaanId") Long perusahaanId, Pageable pageable);

       // Find pelanggan by perusahaan_id and search criteria
       @Query(value = "SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE pp.perusahaan.id = :perusahaanId AND pp.status = '1' AND " +
                     "(LOWER(p.nama) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                     "p.noHp LIKE CONCAT('%', :search, '%') OR " +
                     "LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%')))", countQuery = "SELECT COUNT(p) FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p "
                                   +
                                   "WHERE pp.perusahaan.id = :perusahaanId AND pp.status = '1' AND " +
                                   "(LOWER(p.nama) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                                   "p.noHp LIKE CONCAT('%', :search, '%') OR " +
                                   "LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%')))")
       Page<Pelanggan> findByPerusahaanIdAndSearchAll(@Param("perusahaanId") Long perusahaanId,
                     @Param("search") String search,
                     Pageable pageable);

       // Find pelanggan by perusahaan_id dengan filter status keanggotaan opsional
       // (status null = semua, '1' = aktif, '0' = nonaktif).
       @Query(value = "SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE pp.perusahaan.id = :perusahaanId AND (:status IS NULL OR pp.status = :status)", countQuery = "SELECT COUNT(p) FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p WHERE pp.perusahaan.id = :perusahaanId AND (:status IS NULL OR pp.status = :status)")
       Page<Pelanggan> findByPerusahaanIdAndMembershipStatus(@Param("perusahaanId") Long perusahaanId,
                     @Param("status") String status, Pageable pageable);

       // Idem + pencarian (nama / no_hp / email)
       @Query(value = "SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE pp.perusahaan.id = :perusahaanId AND (:status IS NULL OR pp.status = :status) AND " +
                     "(LOWER(p.nama) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                     "p.noHp LIKE CONCAT('%', :search, '%') OR " +
                     "LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%')))", countQuery = "SELECT COUNT(p) FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p "
                                   +
                                   "WHERE pp.perusahaan.id = :perusahaanId AND (:status IS NULL OR pp.status = :status) AND " +
                                   "(LOWER(p.nama) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                                   "p.noHp LIKE CONCAT('%', :search, '%') OR " +
                                   "LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%')))")
       Page<Pelanggan> findByPerusahaanIdAndMembershipStatusAndSearchAll(@Param("perusahaanId") Long perusahaanId,
                     @Param("status") String status, @Param("search") String search, Pageable pageable);

       // Find pelanggan by id and perusahaan_id (for security / akses tenant)
       @Query("SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE p.id = :id AND pp.perusahaan.id = :perusahaanId AND pp.status = '1'")
       Optional<Pelanggan> findByIdAndPerusahaanId(@Param("id") Integer id, @Param("perusahaanId") Long perusahaanId);

       // Search pelanggan by keyword
       @Query("SELECT p FROM Pelanggan p JOIN PelangganPerusahaan pp ON pp.pelanggan = p " +
                     "WHERE pp.perusahaan.id = :perusahaanId AND pp.status = '1' AND " +
                     "(LOWER(p.nama) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "p.noHp LIKE CONCAT('%', :keyword, '%') OR " +
                     "LOWER(p.email) LIKE LOWER(CONCAT('%', :keyword, '%')))")
       List<Pelanggan> searchByPerusahaanIdAndKeyword(@Param("perusahaanId") Long perusahaanId,
                     @Param("keyword") String keyword);

       // ===================================================================
       // Lookup identitas GLOBAL (lintas perusahaan) — untuk deteksi duplikat
       // ===================================================================

       @Query("SELECT p FROM Pelanggan p WHERE LOWER(p.email) = LOWER(:email) ORDER BY p.id ASC")
       List<Pelanggan> findByEmailIgnoreCaseList(@Param("email") String email);

       @Query("SELECT p FROM Pelanggan p WHERE p.noHp = :noHp ORDER BY p.id ASC")
       List<Pelanggan> findByNoHpList(@Param("noHp") String noHp);

       // Check duplicate email/noHp secara global
       @Query("SELECT COUNT(p) > 0 FROM Pelanggan p WHERE LOWER(p.email) = LOWER(:email)")
       boolean existsByEmailGlobal(@Param("email") String email);

       @Query("SELECT COUNT(p) > 0 FROM Pelanggan p WHERE p.noHp = :noHp")
       boolean existsByNoHpGlobal(@Param("noHp") String noHp);

       // Versi untuk update (kecuali diri sendiri)
       @Query("SELECT COUNT(p) > 0 FROM Pelanggan p WHERE LOWER(p.email) = LOWER(:email) AND p.id != :excludeId")
       boolean existsByEmailGlobalExcludingId(@Param("email") String email, @Param("excludeId") Integer excludeId);

       @Query("SELECT COUNT(p) > 0 FROM Pelanggan p WHERE p.noHp = :noHp AND p.id != :excludeId")
       boolean existsByNoHpGlobalExcludingId(@Param("noHp") String noHp, @Param("excludeId") Integer excludeId);
}
