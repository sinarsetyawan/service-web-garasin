package com.bengkel.mitra_bengkel.service.report;

import com.bengkel.mitra_bengkel.entity.report.DailyReport;
import com.bengkel.mitra_bengkel.entity.report.MonthlyReport;
import com.bengkel.mitra_bengkel.entity.report.ReportBase;
import com.bengkel.mitra_bengkel.repository.MonthlyReportRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Rollup harian: agregasi {@link DailyReport} bulan berjalan & bulan sebelumnya
 * ke dalam {@link MonthlyReport}. Berjalan setiap hari jam 00:05 server time.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MonthlyReportRollup {

    @PersistenceContext
    private EntityManager em;

    private final MonthlyReportRepository monthlyReportRepository;

    /**
     * Setiap hari 00:05 — rollup bulan berjalan & bulan sebelumnya
     * (untuk handle data hari terakhir bulan sebelumnya yang masuk telat).
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void scheduledRollup() {
        log.info("MonthlyReportRollup: mulai rollup bulan berjalan & bulan sebelumnya");
        LocalDate today = LocalDate.now();
        rollupMonth(today.withDayOfMonth(1));
        rollupMonth(today.minusMonths(1).withDayOfMonth(1));
        log.info("MonthlyReportRollup: selesai");
    }

    /**
     * Rollup satu bulan tertentu — upsert semua row (perusahaan, cabang)
     * yang ada daily_report-nya di bulan tersebut.
     */
    @Transactional
    public void rollupMonth(LocalDate firstOfMonth) {
        if (firstOfMonth == null) return;
        LocalDate startOfMonth = firstOfMonth.withDayOfMonth(1);
        LocalDate startOfNextMonth = startOfMonth.plusMonths(1);

        List<DailyReport> rows = em.createQuery(
                "SELECT d FROM DailyReport d WHERE d.tanggal >= :start AND d.tanggal < :end",
                DailyReport.class)
                .setParameter("start", startOfMonth)
                .setParameter("end", startOfNextMonth)
                .getResultList();

        Map<Map.Entry<Long, Long>, List<DailyReport>> grouped = rows.stream()
                .collect(Collectors.groupingBy(d ->
                        new AbstractMap.SimpleEntry<>(d.getPerusahaanId(), d.getCabangId())));

        for (Map.Entry<Map.Entry<Long, Long>, List<DailyReport>> entry : grouped.entrySet()) {
            Long perusahaanId = entry.getKey().getKey();
            Long cabangId = entry.getKey().getValue();
            List<DailyReport> dailyRows = entry.getValue();

            MonthlyReport monthly = monthlyReportRepository
                    .findByPerusahaanIdAndCabangIdAndPeriodeBulan(perusahaanId, cabangId, startOfMonth)
                    .orElseGet(MonthlyReport::new);
            monthly.setPerusahaanId(perusahaanId);
            monthly.setCabangId(cabangId);
            monthly.setPeriodeBulan(startOfMonth);

            sumInto(monthly, dailyRows);
            // Hutang = snapshot saldo berjalan: ambil dari daily terakhir, jangan dijumlah.
            dailyRows.stream()
                    .max(java.util.Comparator.comparing(DailyReport::getTanggal))
                    .ifPresent(latest -> copyHutang(latest, monthly));
            monthlyReportRepository.save(monthly);
        }

        log.info("MonthlyReportRollup: bulan {} → {} (perusahaan,cabang) di-rollup",
                YearMonth.from(startOfMonth), grouped.size());
    }

    /**
     * Sum field-by-field dari list daily ke target monthly/yearly.
     * Field count di-sum biasa; rata_rata_nilai_transaksi dihitung ulang dari pendapatan & jumlah.
     */
    static void sumInto(ReportBase target, List<? extends ReportBase> sources) {
        BigDecimal pendapatanServis = sum(sources, ReportBase::getPendapatanServis);
        BigDecimal pendapatanPenjualan = sum(sources, ReportBase::getPendapatanPenjualan);
        BigDecimal pendapatanTotal = sum(sources, ReportBase::getPendapatanTotal);
        BigDecimal hppBarangServis = sum(sources, ReportBase::getHppBarangServis);
        BigDecimal hppBarangPenjualan = sum(sources, ReportBase::getHppBarangPenjualan);
        BigDecimal hppTotal = sum(sources, ReportBase::getHppTotal);
        BigDecimal revenueBarangServis = sum(sources, ReportBase::getRevenueBarangServis);
        BigDecimal revenueBarangPenjualan = sum(sources, ReportBase::getRevenueBarangPenjualan);
        BigDecimal totalLabaBarang = sum(sources, ReportBase::getTotalLabaBarang);
        BigDecimal totalLabaJasa = sum(sources, ReportBase::getTotalLabaJasa);
        BigDecimal labaKotor = sum(sources, ReportBase::getLabaKotor);
        BigDecimal totalDiskon = sum(sources, ReportBase::getTotalDiskon);
        BigDecimal totalPajak = sum(sources, ReportBase::getTotalPajak);
        BigDecimal totalFeePlatform = sum(sources, ReportBase::getTotalFeePlatform);
        BigDecimal totalRefund = sum(sources, ReportBase::getTotalRefund);
        BigDecimal totalRetur = sum(sources, ReportBase::getTotalRetur);
        BigDecimal totalPembelian = sum(sources, ReportBase::getTotalPembelian);
        BigDecimal pendapatanBersih = sum(sources, ReportBase::getPendapatanBersih);
        BigDecimal arusKasBersih = sum(sources, ReportBase::getArusKasBersih);

        int jumlahTransaksiServis = sumInt(sources, ReportBase::getJumlahTransaksiServis);
        int jumlahTransaksiPenjualan = sumInt(sources, ReportBase::getJumlahTransaksiPenjualan);
        int jumlahPelangganUnik = sumInt(sources, ReportBase::getJumlahPelangganUnik);
        int jumlahPelangganBaru = sumInt(sources, ReportBase::getJumlahPelangganBaru);
        int jumlahTransaksiPembelian = sumInt(sources, ReportBase::getJumlahTransaksiPembelian);

        int totalTx = jumlahTransaksiServis + jumlahTransaksiPenjualan;
        BigDecimal rataRata = totalTx > 0
                ? pendapatanTotal.divide(BigDecimal.valueOf(totalTx), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        target.setPendapatanServis(pendapatanServis);
        target.setPendapatanPenjualan(pendapatanPenjualan);
        target.setPendapatanTotal(pendapatanTotal);
        target.setHppBarangServis(hppBarangServis);
        target.setHppBarangPenjualan(hppBarangPenjualan);
        target.setHppTotal(hppTotal);
        target.setRevenueBarangServis(revenueBarangServis);
        target.setRevenueBarangPenjualan(revenueBarangPenjualan);
        target.setTotalLabaBarang(totalLabaBarang);
        target.setTotalLabaJasa(totalLabaJasa);
        target.setLabaKotor(labaKotor);
        target.setTotalDiskon(totalDiskon);
        target.setTotalPajak(totalPajak);
        target.setTotalFeePlatform(totalFeePlatform);
        target.setTotalRefund(totalRefund);
        target.setTotalRetur(totalRetur);
        target.setTotalPembelian(totalPembelian);
        target.setPendapatanBersih(pendapatanBersih);
        target.setArusKasBersih(arusKasBersih);
        target.setJumlahTransaksiServis(jumlahTransaksiServis);
        target.setJumlahTransaksiPenjualan(jumlahTransaksiPenjualan);
        target.setJumlahPelangganUnik(jumlahPelangganUnik);
        target.setJumlahPelangganBaru(jumlahPelangganBaru);
        target.setJumlahTransaksiPembelian(jumlahTransaksiPembelian);
        target.setRataRataNilaiTransaksi(rataRata);
    }

    /**
     * Salin field hutang (snapshot saldo berjalan) apa adanya dari {@code source} ke
     * {@code target}. Dipakai rollup bulanan/tahunan yang memakai nilai periode terakhir,
     * bukan hasil penjumlahan seperti field arus lainnya.
     */
    static void copyHutang(ReportBase source, ReportBase target) {
        target.setTotalSisaHutang(source.getTotalSisaHutang());
        target.setTotalHutangJatuhTempo(source.getTotalHutangJatuhTempo());
        target.setJumlahPembelianHutang(source.getJumlahPembelianHutang());
    }

    private static BigDecimal sum(List<? extends ReportBase> rows, java.util.function.Function<ReportBase, BigDecimal> fn) {
        return rows.stream()
                .map(fn)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static int sumInt(List<? extends ReportBase> rows, java.util.function.Function<ReportBase, Integer> fn) {
        return rows.stream()
                .map(fn)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
    }
}
