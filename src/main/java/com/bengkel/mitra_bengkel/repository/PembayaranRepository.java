package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Pembayaran;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PembayaranRepository extends JpaRepository<Pembayaran, Long> {

    Optional<Pembayaran> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    /** Idempotensi anti catat-ganda: cek pembayaran POSTED untuk sumber otomatis. */
    boolean existsByPerusahaanIdAndReferensiTipeAndReferensiIdAndStatus(
            Long perusahaanId, String referensiTipe, Long referensiId, String status);

    /** Ambil pembayaran (mis. POSTED) untuk sebuah dokumen sumber — dipakai saat void reversal. */
    Optional<Pembayaran> findByPerusahaanIdAndReferensiTipeAndReferensiIdAndStatus(
            Long perusahaanId, String referensiTipe, Long referensiId, String status);

    @Query("SELECT p FROM Pembayaran p WHERE p.perusahaan.id = :perusahaanId "
            + "AND (:referensiTipe IS NULL OR p.referensiTipe = :referensiTipe) "
            + "AND (:status IS NULL OR p.status = :status) "
            + "AND (:search IS NULL OR LOWER(p.kode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Pembayaran> findAllByFilter(@Param("perusahaanId") Long perusahaanId,
            @Param("referensiTipe") String referensiTipe,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable);
}
