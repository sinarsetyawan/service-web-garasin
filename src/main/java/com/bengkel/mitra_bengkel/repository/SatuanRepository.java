package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Satuan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SatuanRepository extends JpaRepository<Satuan, Long> {
    Optional<Satuan> findByKodeSatuan(String kodeSatuan);
}
