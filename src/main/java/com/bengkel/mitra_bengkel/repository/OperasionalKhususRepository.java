package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.OperasionalKhusus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OperasionalKhususRepository extends JpaRepository<OperasionalKhusus, Long> {

    Optional<OperasionalKhusus> findByCabangIdAndTanggal(Long cabangId, LocalDate tanggal);

    List<OperasionalKhusus> findByCabangIdOrderByTanggalDesc(Long cabangId);

    Optional<OperasionalKhusus> findByIdAndCabangId(Long id, Long cabangId);
}
