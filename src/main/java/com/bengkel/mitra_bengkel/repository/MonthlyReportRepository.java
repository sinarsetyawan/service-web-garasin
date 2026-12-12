package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.report.MonthlyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MonthlyReportRepository extends JpaRepository<MonthlyReport, Long> {

    Optional<MonthlyReport> findByPerusahaanIdAndCabangIdAndPeriodeBulan(Long perusahaanId, Long cabangId, LocalDate periodeBulan);

    List<MonthlyReport> findByPerusahaanIdAndPeriodeBulan(Long perusahaanId, LocalDate periodeBulan);

    List<MonthlyReport> findByPerusahaanIdAndCabangIdAndPeriodeBulanBetween(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end);

    List<MonthlyReport> findByPerusahaanIdAndPeriodeBulanBetween(Long perusahaanId, LocalDate start, LocalDate end);
}
