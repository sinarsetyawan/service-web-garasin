package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.report.DailyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyReportRepository extends JpaRepository<DailyReport, Long> {

    Optional<DailyReport> findByPerusahaanIdAndCabangIdAndTanggal(Long perusahaanId, Long cabangId, LocalDate tanggal);

    List<DailyReport> findByPerusahaanIdAndCabangIdAndTanggalBetween(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end);

    List<DailyReport> findByPerusahaanIdAndTanggalBetween(Long perusahaanId, LocalDate start, LocalDate end);
}
