package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.LayananCabang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface LayananCabangRepository extends JpaRepository<LayananCabang, Long> {

    Optional<LayananCabang> findByLayananIdAndCabangId(Long layananId, Long cabangId);

    List<LayananCabang> findByLayananIdInAndCabangId(Collection<Long> layananIds, Long cabangId);

    List<LayananCabang> findByLayananId(Long layananId);

    boolean existsByLayananIdAndCabangId(Long layananId, Long cabangId);
}
