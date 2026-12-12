package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.NomorTransaksi;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NomorTransaksiRepository extends JpaRepository<NomorTransaksi, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<NomorTransaksi> findByPerusahaanIdAndCabangIdAndTipeTransaksiAndPeriode(
            Long perusahaanId,
            Long cabangId,
            String tipeTransaksi,
            String periode);

}
