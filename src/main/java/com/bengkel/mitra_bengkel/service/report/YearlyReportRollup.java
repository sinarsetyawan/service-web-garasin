package com.bengkel.mitra_bengkel.service.report;

import com.bengkel.mitra_bengkel.entity.report.MonthlyReport;
import com.bengkel.mitra_bengkel.entity.report.YearlyReport;
import com.bengkel.mitra_bengkel.repository.YearlyReportRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Rollup harian: agregasi {@link MonthlyReport} tahun berjalan & tahun sebelumnya
 * ke dalam {@link YearlyReport}. Berjalan setiap hari jam 00:10 server time
 * (setelah {@link MonthlyReportRollup}).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class YearlyReportRollup {

    @PersistenceContext
    private EntityManager em;

    private final YearlyReportRepository yearlyReportRepository;

    @Scheduled(cron = "0 10 0 * * *")
    public void scheduledRollup() {
        log.info("YearlyReportRollup: mulai rollup tahun berjalan & tahun sebelumnya");
        LocalDate today = LocalDate.now();
        rollupYear(today.withDayOfYear(1));
        rollupYear(today.minusYears(1).withDayOfYear(1));
        log.info("YearlyReportRollup: selesai");
    }

    @Transactional
    public void rollupYear(LocalDate firstOfYear) {
        if (firstOfYear == null) return;
        LocalDate startOfYear = firstOfYear.withDayOfYear(1);
        LocalDate startOfNextYear = startOfYear.plusYears(1);

        List<MonthlyReport> rows = em.createQuery(
                "SELECT m FROM MonthlyReport m WHERE m.periodeBulan >= :start AND m.periodeBulan < :end",
                MonthlyReport.class)
                .setParameter("start", startOfYear)
                .setParameter("end", startOfNextYear)
                .getResultList();

        Map<Map.Entry<Long, Long>, List<MonthlyReport>> grouped = rows.stream()
                .collect(Collectors.groupingBy(m ->
                        new AbstractMap.SimpleEntry<>(m.getPerusahaanId(), m.getCabangId())));

        for (Map.Entry<Map.Entry<Long, Long>, List<MonthlyReport>> entry : grouped.entrySet()) {
            Long perusahaanId = entry.getKey().getKey();
            Long cabangId = entry.getKey().getValue();
            List<MonthlyReport> monthlyRows = entry.getValue();

            YearlyReport yearly = yearlyReportRepository
                    .findByPerusahaanIdAndCabangIdAndPeriodeTahun(perusahaanId, cabangId, startOfYear)
                    .orElseGet(YearlyReport::new);
            yearly.setPerusahaanId(perusahaanId);
            yearly.setCabangId(cabangId);
            yearly.setPeriodeTahun(startOfYear);

            MonthlyReportRollup.sumInto(yearly, monthlyRows);
            // Hutang = snapshot saldo berjalan: ambil dari bulan terakhir, jangan dijumlah.
            monthlyRows.stream()
                    .max(java.util.Comparator.comparing(MonthlyReport::getPeriodeBulan))
                    .ifPresent(latest -> MonthlyReportRollup.copyHutang(latest, yearly));
            yearlyReportRepository.save(yearly);
        }

        log.info("YearlyReportRollup: tahun {} → {} (perusahaan,cabang) di-rollup",
                Year.from(startOfYear), grouped.size());
    }
}
