package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TransaksiRefund;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransaksiRefundRepository extends JpaRepository<TransaksiRefund, Long> {

        Optional<TransaksiRefund> findByKodeRefund(String kodeRefund);

        List<TransaksiRefund> findAllByTransaksiId(Long transaksiId);

        long countByTransaksiId(Long transaksiId);

        @Query("SELECT COUNT(r) FROM TransaksiRefund r WHERE r.transaksi.id = :transaksiId AND r.id != :refundId")
        long countByTransaksiIdAndIdNot(@Param("transaksiId") Long transaksiId, @Param("refundId") Long refundId);

        @Query("SELECT r FROM TransaksiRefund r " +
                        "JOIN r.transaksi t " +
                        "WHERE r.perusahaan.id = :perusahaanId " +
                        "AND (:cabangId IS NULL OR r.cabang.id = :cabangId) " +
                        "AND (:search IS NULL OR r.kodeRefund LIKE :search OR t.kodeTransaksi LIKE :search) " +
                        "AND (:status IS NULL OR r.status = :status) " +
                        "AND (CAST(:startDate AS timestamp) IS NULL OR r.createdAt >= :startDate) " +
                        "AND (CAST(:endDate AS timestamp) IS NULL OR r.createdAt < :endDate)")
        Page<TransaksiRefund> findAllWithPagination(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId,
                        @Param("search") String search,
                        @Param("status") String status,
                        @Param("startDate") LocalDateTime startDate,
                        @Param("endDate") LocalDateTime endDate,
                        Pageable pageable);
}
