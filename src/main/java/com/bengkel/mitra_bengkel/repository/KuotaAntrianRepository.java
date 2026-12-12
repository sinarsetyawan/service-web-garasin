package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.KuotaAntrian;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KuotaAntrianRepository extends JpaRepository<KuotaAntrian, Long> {

    Optional<KuotaAntrian> findByPerusahaanIdAndCabangId(Long perusahaanId, Long cabangId);

    List<KuotaAntrian> findAllByPerusahaanId(Long perusahaanId);

    Optional<KuotaAntrian> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    Optional<KuotaAntrian> findByIdAndPerusahaanIdAndCabangId(Long id, Long perusahaanId, Long cabangId);
}
