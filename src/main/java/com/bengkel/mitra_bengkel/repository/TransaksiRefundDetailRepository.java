package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TransaksiRefundDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TransaksiRefundDetailRepository extends JpaRepository<TransaksiRefundDetail, Long> {

        /**
         * Returns the total qty already refunded for a given transaksi_barang_id.
         * Used to prevent over-refunding items.
         */
        @Query("SELECT COALESCE(SUM(d.qty), 0) FROM TransaksiRefundDetail d " +
                        "WHERE d.transaksiBarang.id = :transaksiBarangId " +
                        "AND d.refund.status <> 'batal'")
        int sumQtyByTransaksiBarangId(@Param("transaksiBarangId") Long transaksiBarangId);

        /**
         * Checks whether a layanan has already been refunded.
         */
        @Query("SELECT COUNT(d) > 0 FROM TransaksiRefundDetail d " +
                        "WHERE d.transaksiLayanan.id = :transaksiLayananId " +
                        "AND d.refund.status <> 'batal'")
        boolean existsByTransaksiLayananId(@Param("transaksiLayananId") Long transaksiLayananId);

        /**
         * Returns the total qty already refunded for a given transaksi_barang_id,
         * EXCLUDING a specific refund (used when updating an existing refund).
         */
        @Query("SELECT COALESCE(SUM(d.qty), 0) FROM TransaksiRefundDetail d " +
                        "WHERE d.transaksiBarang.id = :transaksiBarangId " +
                        "AND d.refund.status <> 'batal' " +
                        "AND d.refund.id <> :excludeRefundId")
        int sumQtyByTransaksiBarangIdExcludingRefund(
                        @Param("transaksiBarangId") Long transaksiBarangId,
                        @Param("excludeRefundId") Long excludeRefundId);

        /**
         * Checks whether a layanan has already been refunded, EXCLUDING a specific
         * refund (used when updating an existing refund).
         */
        @Query("SELECT COUNT(d) > 0 FROM TransaksiRefundDetail d " +
                        "WHERE d.transaksiLayanan.id = :transaksiLayananId " +
                        "AND d.refund.status <> 'batal' " +
                        "AND d.refund.id <> :excludeRefundId")
        boolean existsByTransaksiLayananIdExcludingRefund(
                        @Param("transaksiLayananId") Long transaksiLayananId,
                        @Param("excludeRefundId") Long excludeRefundId);
}
