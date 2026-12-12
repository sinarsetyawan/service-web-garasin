package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Operasional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OperasionalRepository extends JpaRepository<Operasional, Long> {

    Optional<Operasional> findByCabangIdAndHari(Long cabangId, Integer hari);

    List<Operasional> findByCabangIdOrderByHari(Long cabangId);

    Optional<Operasional> findByIdAndCabangId(Long id, Long cabangId);
}
