package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PembayaranDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PembayaranDetailRepository extends JpaRepository<PembayaranDetail, Long> {

    List<PembayaranDetail> findByPembayaranId(Long pembayaranId);
}
