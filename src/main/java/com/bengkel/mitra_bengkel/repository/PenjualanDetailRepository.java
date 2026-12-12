package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PenjualanDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PenjualanDetailRepository extends JpaRepository<PenjualanDetail, Long> {
}
