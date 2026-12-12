package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.ReturDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReturDetailRepository extends JpaRepository<ReturDetail, Long> {

        List<ReturDetail> findAllByReturId(Long returId);

        @Query("SELECT COALESCE(SUM(rd.jumlah), 0) FROM ReturDetail rd " +
                        "WHERE rd.penjualanDetail.id = :penjualanDetailId")
        int sumJumlahByPenjualanDetailId(@Param("penjualanDetailId") Long penjualanDetailId);

        @Query("SELECT COALESCE(SUM(rd.jumlah), 0) FROM ReturDetail rd " +
                        "WHERE rd.penjualanDetail.id = :penjualanDetailId " +
                        "AND rd.retur.id <> :returId")
        int sumJumlahByPenjualanDetailIdExcludingRetur(
                        @Param("penjualanDetailId") Long penjualanDetailId,
                        @Param("returId") Long returId);

        @Query("SELECT COALESCE(SUM(rd.jumlah), 0) FROM ReturDetail rd " +
                        "WHERE rd.pembelianDetail.id = :pembelianDetailId")
        int sumJumlahByPembelianDetailId(@Param("pembelianDetailId") Long pembelianDetailId);

        @Query("SELECT COALESCE(SUM(rd.jumlah), 0) FROM ReturDetail rd " +
                        "WHERE rd.pembelianDetail.id = :pembelianDetailId " +
                        "AND rd.retur.id <> :returId")
        int sumJumlahByPembelianDetailIdExcludingRetur(
                        @Param("pembelianDetailId") Long pembelianDetailId,
                        @Param("returId") Long returId);

        List<ReturDetail> findAllByPenjualanDetailId(Long penjualanDetailId);

        List<ReturDetail> findAllByPembelianDetailId(Long pembelianDetailId);

        @Query("SELECT rd FROM ReturDetail rd WHERE rd.penjualanDetail.id = :penjualanDetailId AND rd.retur.id <> :returId")
        List<ReturDetail> findAllByPenjualanDetailIdExcludingRetur(
                        @Param("penjualanDetailId") Long penjualanDetailId,
                        @Param("returId") Long returId);

        @Query("SELECT rd FROM ReturDetail rd WHERE rd.pembelianDetail.id = :pembelianDetailId AND rd.retur.id <> :returId")
        List<ReturDetail> findAllByPembelianDetailIdExcludingRetur(
                        @Param("pembelianDetailId") Long pembelianDetailId,
                        @Param("returId") Long returId);
}
