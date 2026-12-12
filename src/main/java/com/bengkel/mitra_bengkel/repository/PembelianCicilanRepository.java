package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.PembelianCicilan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PembelianCicilanRepository extends JpaRepository<PembelianCicilan, Long> {
    List<PembelianCicilan> findByPembelianId(Long pembelianId);
}
