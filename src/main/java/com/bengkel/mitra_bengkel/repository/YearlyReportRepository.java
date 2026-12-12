package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.report.YearlyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface YearlyReportRepository extends JpaRepository<YearlyReport, Long> {

    Optional<YearlyReport> findByPerusahaanIdAndCabangIdAndPeriodeTahun(Long perusahaanId, Long cabangId, LocalDate periodeTahun);

    List<YearlyReport> findByPerusahaanIdAndPeriodeTahun(Long perusahaanId, LocalDate periodeTahun);

    List<YearlyReport> findByPerusahaanIdAndCabangIdAndPeriodeTahunBetween(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end);

    List<YearlyReport> findByPerusahaanIdAndPeriodeTahunBetween(Long perusahaanId, LocalDate start, LocalDate end);
}
