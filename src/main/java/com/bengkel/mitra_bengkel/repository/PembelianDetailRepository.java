package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PembelianDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PembelianDetailRepository extends JpaRepository<PembelianDetail, Long> {
    List<PembelianDetail> findByPembelianId(Long pembelianId);
}
