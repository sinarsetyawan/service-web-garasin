package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.BarangBarcode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BarangBarcodeRepository extends JpaRepository<BarangBarcode, Long> {

    List<BarangBarcode> findByBarangId(Long barangId);

    List<BarangBarcode> findByBarangIdIn(Collection<Long> barangIds);

    Optional<BarangBarcode> findByPerusahaanIdAndBarcode(Long perusahaanId, String barcode);

    boolean existsByPerusahaanIdAndBarcode(Long perusahaanId, String barcode);

    void deleteByBarangId(Long barangId);
}
