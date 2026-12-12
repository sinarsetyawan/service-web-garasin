package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PromoUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PromoUsageRepository extends JpaRepository<PromoUsage, Long> {

    List<PromoUsage> findByTransaksiId(Long transaksiId);

    List<PromoUsage> findByPenjualanId(Long penjualanId);

    boolean existsByPromoIdAndTransaksiId(Long promoId, Long transaksiId);

    boolean existsByPromoIdAndPenjualanId(Long promoId, Long penjualanId);
}
