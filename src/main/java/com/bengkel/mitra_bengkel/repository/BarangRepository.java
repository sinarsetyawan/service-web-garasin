package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Barang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

@Repository
public interface BarangRepository extends JpaRepository<Barang, Long> {

        // Fase 2: barang = master per-perusahaan. Visibilitas di sebuah cabang =
        // punya baris barang_stok AKTIF untuk cabang tsb.

        Optional<Barang> findByIdAndPerusahaanId(Long id, Long perusahaanId);

        @Query("SELECT b FROM Barang b WHERE b.perusahaan.id = :perusahaanId "
                        + "AND EXISTS (SELECT 1 FROM BarangStok bs WHERE bs.barang = b AND bs.cabang.id = :cabangId AND bs.status = 'AKTIF')")
        List<Barang> findAllVisibleInCabang(@Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId);

        // Visibilitas & filter status di halaman cabang mengacu ke barang_stok.status
        // (bukan b.status master). status=NULL → semua (AKTIF + NON_AKTIF) yang punya
        // baris stok cabang; status='AKTIF' → hanya aktif cabang (dipakai POS/transaksi).
        @Query("SELECT b FROM Barang b WHERE b.perusahaan.id = :perusahaanId "
                        + "AND EXISTS (SELECT 1 FROM BarangStok bs WHERE bs.barang = b AND bs.cabang.id = :cabangId "
                        + "AND (:status IS NULL OR bs.status = :status))")
        Page<Barang> findAllByPerusahaanIdAndCabangIdAndStatus(@Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId, @Param("status") String status, Pageable pageable);

        @Query("SELECT b FROM Barang b WHERE b.perusahaan.id = :perusahaanId "
                        + "AND EXISTS (SELECT 1 FROM BarangStok bs WHERE bs.barang = b AND bs.cabang.id = :cabangId "
                        + "AND (:status IS NULL OR bs.status = :status)) "
                        + "AND (LOWER(b.namaBarang) LIKE LOWER(CONCAT('%', :search, '%')) "
                        + "OR LOWER(b.kodeBarang) LIKE LOWER(CONCAT('%', :search, '%')) "
                        + "OR EXISTS (SELECT 1 FROM BarangBarcode bc WHERE bc.barang = b AND LOWER(bc.barcode) LIKE LOWER(CONCAT('%', :search, '%'))))")
        Page<Barang> searchByKeywordAndTenantAndStatus(@Param("search") String search,
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId, @Param("status") String status, Pageable pageable);

        // ── Master (lintas cabang): tampilkan SEMUA master per-perusahaan tanpa
        // syarat barang_stok AKTIF, agar barang yang non-aktif di cabang tetap bisa
        // dikelola & diaktifkan kembali. Status yang difilter = b.status (master).

        @Query("SELECT b FROM Barang b WHERE b.perusahaan.id = :perusahaanId "
                        + "AND (:status IS NULL OR b.status = :status)")
        Page<Barang> findAllMasterByPerusahaanIdAndStatus(@Param("perusahaanId") Long perusahaanId,
                        @Param("status") String status, Pageable pageable);

        @Query("SELECT b FROM Barang b WHERE b.perusahaan.id = :perusahaanId "
                        + "AND (LOWER(b.namaBarang) LIKE LOWER(CONCAT('%', :search, '%')) "
                        + "OR LOWER(b.kodeBarang) LIKE LOWER(CONCAT('%', :search, '%')) "
                        + "OR EXISTS (SELECT 1 FROM BarangBarcode bc WHERE bc.barang = b AND LOWER(bc.barcode) LIKE LOWER(CONCAT('%', :search, '%')))) "
                        + "AND (:status IS NULL OR b.status = :status)")
        Page<Barang> searchMasterByKeywordAndPerusahaanIdAndStatus(@Param("search") String search,
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("status") String status, Pageable pageable);

        boolean existsByKategori_Id(Long kategoriId);

        boolean existsByPerusahaan_IdAndNamaBarangIgnoreCase(Long perusahaanId, String namaBarang);
}
