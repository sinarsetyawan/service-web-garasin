package com.bengkel.mitra_bengkel.service.report;

import com.bengkel.mitra_bengkel.entity.report.DailyReport;
import com.bengkel.mitra_bengkel.event.ReportRecomputeEvent;
import com.bengkel.mitra_bengkel.repository.DailyReportRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Listener async untuk event {@link ReportRecomputeEvent}.
 * Setiap event akan me-recompute row daily_report untuk
 * (perusahaan_id, cabang_id, tanggal) yang terdampak — strategi
 * recompute-from-scratch, bukan delta tracking, supaya self-healing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DailyReportAggregator {

    @PersistenceContext
    private EntityManager em;

    private final DailyReportRepository dailyReportRepository;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReportRecompute(ReportRecomputeEvent event) {
        if (event.getPerusahaanId() == null || event.getTanggalAffected() == null) return;
        for (LocalDate tanggal : event.getTanggalAffected()) {
            try {
                recompute(event.getPerusahaanId(), event.getCabangId(), tanggal);
            } catch (Exception ex) {
                log.error("Gagal recompute daily_report perusahaan={} cabang={} tanggal={}: {}",
                        event.getPerusahaanId(), event.getCabangId(), tanggal, ex.getMessage(), ex);
            }
        }
    }

    @Transactional
    public void recompute(Long perusahaanId, Long cabangId, LocalDate tanggal) {
        if (perusahaanId == null || tanggal == null) return;

        LocalDateTime startOfDay = tanggal.atStartOfDay();
        LocalDateTime endOfDay = tanggal.plusDays(1).atStartOfDay();

        // ── Transaksi servis (header) ──
        Object[] txAgg = singleRow(
                "SELECT COALESCE(SUM(t.finalTotalBiaya), 0), COUNT(t.id), " +
                        "COALESCE(SUM(t.diskon), 0), COALESCE(SUM(t.nilaiPajak), 0), COALESCE(SUM(t.feePlatform), 0) " +
                        "FROM Transaksi t " +
                        "WHERE t.perusahaan.id = :pid AND t.cabang.id = :cid " +
                        "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                        "AND t.statusPembayaran = 'lunas'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal pendapatanServis = bd(txAgg[0]);
        long jumlahServis = lng(txAgg[1]);
        BigDecimal diskonServis = bd(txAgg[2]);
        BigDecimal pajakServis = bd(txAgg[3]);
        BigDecimal feeServis = bd(txAgg[4]);

        // ── TransaksiBarang (HPP & revenue barang servis) ──
        Object[] tbAgg = singleRow(
                "SELECT COALESCE(SUM(tb.hargaBeliBarangSnapshot * tb.jumlah), 0), " +
                        "COALESCE(SUM(tb.hargaBarangSnapshot * tb.jumlah), 0) " +
                        "FROM TransaksiBarang tb JOIN tb.transaksi t " +
                        "WHERE t.perusahaan.id = :pid AND t.cabang.id = :cid " +
                        "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                        "AND t.statusPembayaran = 'lunas'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal hppBarangServis = bd(tbAgg[0]);
        BigDecimal revenueBarangServis = bd(tbAgg[1]);

        // ── TransaksiLayanan (revenue jasa) ──
        Object[] tlAgg = singleRow(
                "SELECT COALESCE(SUM(tl.hargaLayananSnapshot), 0) " +
                        "FROM TransaksiLayanan tl JOIN tl.transaksi t " +
                        "WHERE t.perusahaan.id = :pid AND t.cabang.id = :cid " +
                        "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                        "AND t.statusPembayaran = 'lunas'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal totalLabaJasa = bd(tlAgg[0]);

        // ── Penjualan (header) ──
        Object[] pjAgg = singleRow(
                "SELECT COALESCE(SUM(p.finalTotal), 0), COUNT(p.id), " +
                        "COALESCE(SUM(p.diskon), 0), COALESCE(SUM(p.nilaiPajak), 0), COALESCE(SUM(p.feePlatform), 0) " +
                        "FROM Penjualan p " +
                        "WHERE p.perusahaan.id = :pid AND p.cabang.id = :cid " +
                        "AND p.createdAt >= :start AND p.createdAt < :end " +
                        "AND p.statusPembayaran = 'lunas'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal pendapatanPenjualan = bd(pjAgg[0]);
        long jumlahPenjualan = lng(pjAgg[1]);
        BigDecimal diskonPenjualan = bd(pjAgg[2]);
        BigDecimal pajakPenjualan = bd(pjAgg[3]);
        BigDecimal feePenjualan = bd(pjAgg[4]);

        // ── PenjualanDetail (HPP & revenue barang penjualan) ──
        Object[] pdAgg = singleRow(
                "SELECT COALESCE(SUM(pd.hargaBeliBarangSnapshot * pd.jumlah), 0), " +
                        "COALESCE(SUM(pd.hargaBarangSnapshot * pd.jumlah), 0) " +
                        "FROM PenjualanDetail pd JOIN pd.penjualan p " +
                        "WHERE p.perusahaan.id = :pid AND p.cabang.id = :cid " +
                        "AND p.createdAt >= :start AND p.createdAt < :end " +
                        "AND p.statusPembayaran = 'lunas'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal hppBarangPenjualan = bd(pdAgg[0]);
        BigDecimal revenueBarangPenjualan = bd(pdAgg[1]);

        // ── Pembelian ──
        Object[] pbAgg = singleRow(
                "SELECT COALESCE(SUM(pb.finalTotal), 0), COUNT(pb.id) " +
                        "FROM Pembelian pb " +
                        "WHERE pb.perusahaan.id = :pid AND pb.cabang.id = :cid " +
                        "AND pb.tanggalPembelian >= :start AND pb.tanggalPembelian < :end " +
                        "AND pb.statusPembelian = 'lunas'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal totalPembelian = bd(pbAgg[0]);
        long jumlahPembelian = lng(pbAgg[1]);

        // ── Hutang supplier (snapshot saldo berjalan, TANPA filter tanggal) ──
        // Total sisa hutang untuk pembelian yang masih 'cicil' (belum lunas),
        // beserta porsi yang sudah lewat jatuh tempo dan jumlah pembeliannya.
        Object[] hutangAgg = em.createQuery(
                "SELECT COALESCE(SUM(pb.sisaHutang), 0), " +
                        "COALESCE(SUM(CASE WHEN pb.jatuhTempo IS NOT NULL AND pb.jatuhTempo < :now THEN pb.sisaHutang ELSE 0 END), 0), " +
                        "COUNT(pb.id) " +
                        "FROM Pembelian pb " +
                        "WHERE pb.perusahaan.id = :pid AND pb.cabang.id = :cid " +
                        "AND pb.statusPembelian = 'cicil'", Object[].class)
                .setParameter("pid", perusahaanId)
                .setParameter("cid", cabangId)
                .setParameter("now", LocalDateTime.now())
                .getResultList()
                .stream().findFirst().orElse(new Object[3]);
        BigDecimal totalSisaHutang = bd(hutangAgg[0]);
        BigDecimal totalHutangJatuhTempo = bd(hutangAgg[1]);
        long jumlahPembelianHutang = lng(hutangAgg[2]);

        // ── Retur ──
        Object[] retAgg = singleRow(
                "SELECT COALESCE(SUM(r.totalPengembalian), 0) " +
                        "FROM Retur r " +
                        "WHERE r.perusahaan.id = :pid AND r.cabang.id = :cid " +
                        "AND r.tanggalRetur >= :start AND r.tanggalRetur < :end " +
                        "AND r.statusRetur <> 'draft'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal totalRetur = bd(retAgg[0]);

        // ── TransaksiRefund ──
        Object[] refAgg = singleRow(
                "SELECT COALESCE(SUM(tr.totalRefund), 0) " +
                        "FROM TransaksiRefund tr " +
                        "WHERE tr.perusahaan.id = :pid AND tr.cabang.id = :cid " +
                        "AND tr.createdAt >= :start AND tr.createdAt < :end " +
                        "AND tr.status <> 'draft'",
                perusahaanId, cabangId, startOfDay, endOfDay);
        BigDecimal totalRefund = bd(refAgg[0]);

        // ── Pelanggan unik (gabungan distinct dari servis + penjualan) ──
        Set<Object> distinctPelanggan = new HashSet<>();
        distinctPelanggan.addAll(em.createQuery(
                "SELECT DISTINCT t.pelanggan.id FROM Transaksi t " +
                        "WHERE t.perusahaan.id = :pid AND t.cabang.id = :cid " +
                        "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                        "AND t.statusPembayaran = 'lunas'", Object.class)
                .setParameter("pid", perusahaanId)
                .setParameter("cid", cabangId)
                .setParameter("start", startOfDay)
                .setParameter("end", endOfDay)
                .getResultList());
        distinctPelanggan.addAll(em.createQuery(
                "SELECT DISTINCT p.pelanggan.id FROM Penjualan p " +
                        "WHERE p.perusahaan.id = :pid AND p.cabang.id = :cid " +
                        "AND p.createdAt >= :start AND p.createdAt < :end " +
                        "AND p.statusPembayaran = 'lunas'", Object.class)
                .setParameter("pid", perusahaanId)
                .setParameter("cid", cabangId)
                .setParameter("start", startOfDay)
                .setParameter("end", endOfDay)
                .getResultList());
        int jumlahPelangganUnik = distinctPelanggan.size();

        // ── Pelanggan baru (perusahaan-level: pelanggan yg bergabung ke perusahaan ini pada tanggal ini) ──
        // Identitas Pelanggan kini global; keanggotaan per-tenant ada di PelangganPerusahaan.
        Long jumlahPelangganBaruLong = em.createQuery(
                "SELECT COUNT(pp.id) FROM PelangganPerusahaan pp " +
                        "WHERE pp.perusahaan.id = :pid " +
                        "AND pp.joinedAt >= :start AND pp.joinedAt < :end", Long.class)
                .setParameter("pid", perusahaanId)
                .setParameter("start", startOfDay)
                .setParameter("end", endOfDay)
                .getSingleResult();
        int jumlahPelangganBaru = jumlahPelangganBaruLong != null ? jumlahPelangganBaruLong.intValue() : 0;

        // ── Derived metrics ──
        BigDecimal pendapatanTotal = pendapatanServis.add(pendapatanPenjualan);
        BigDecimal hppTotal = hppBarangServis.add(hppBarangPenjualan);
        BigDecimal totalLabaBarang = revenueBarangServis.add(revenueBarangPenjualan).subtract(hppTotal);
        BigDecimal labaKotor = totalLabaBarang.add(totalLabaJasa);
        BigDecimal totalDiskon = diskonServis.add(diskonPenjualan);
        BigDecimal totalPajak = pajakServis.add(pajakPenjualan);
        BigDecimal totalFee = feeServis.add(feePenjualan);
        BigDecimal pendapatanBersih = pendapatanTotal.subtract(totalRefund).subtract(totalRetur);
        BigDecimal arusKasBersih = pendapatanBersih.subtract(totalPembelian);
        long jumlahTransaksiTotal = jumlahServis + jumlahPenjualan;
        BigDecimal rataRata = jumlahTransaksiTotal > 0
                ? pendapatanTotal.divide(BigDecimal.valueOf(jumlahTransaksiTotal), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // ── Upsert ──
        DailyReport report = dailyReportRepository
                .findByPerusahaanIdAndCabangIdAndTanggal(perusahaanId, cabangId, tanggal)
                .orElseGet(DailyReport::new);
        report.setPerusahaanId(perusahaanId);
        report.setCabangId(cabangId);
        report.setTanggal(tanggal);
        report.setPendapatanServis(pendapatanServis);
        report.setPendapatanPenjualan(pendapatanPenjualan);
        report.setPendapatanTotal(pendapatanTotal);
        report.setHppBarangServis(hppBarangServis);
        report.setHppBarangPenjualan(hppBarangPenjualan);
        report.setHppTotal(hppTotal);
        report.setRevenueBarangServis(revenueBarangServis);
        report.setRevenueBarangPenjualan(revenueBarangPenjualan);
        report.setTotalLabaBarang(totalLabaBarang);
        report.setTotalLabaJasa(totalLabaJasa);
        report.setLabaKotor(labaKotor);
        report.setJumlahTransaksiServis((int) jumlahServis);
        report.setJumlahTransaksiPenjualan((int) jumlahPenjualan);
        report.setJumlahPelangganUnik(jumlahPelangganUnik);
        report.setTotalDiskon(totalDiskon);
        report.setTotalPajak(totalPajak);
        report.setTotalFeePlatform(totalFee);
        report.setTotalRefund(totalRefund);
        report.setTotalRetur(totalRetur);
        report.setTotalPembelian(totalPembelian);
        report.setPendapatanBersih(pendapatanBersih);
        report.setArusKasBersih(arusKasBersih);
        report.setRataRataNilaiTransaksi(rataRata);
        report.setJumlahPelangganBaru(jumlahPelangganBaru);
        report.setJumlahTransaksiPembelian((int) jumlahPembelian);
        report.setTotalSisaHutang(totalSisaHutang);
        report.setTotalHutangJatuhTempo(totalHutangJatuhTempo);
        report.setJumlahPembelianHutang((int) jumlahPembelianHutang);

        dailyReportRepository.save(report);
        log.debug("daily_report recomputed perusahaan={} cabang={} tanggal={} laba_kotor={}",
                perusahaanId, cabangId, tanggal, labaKotor);
    }

    // ── helpers ──

    private Object[] singleRow(String jpql, Long pid, Long cid, LocalDateTime start, LocalDateTime end) {
        List<Object[]> rows = em.createQuery(jpql, Object[].class)
                .setParameter("pid", pid)
                .setParameter("cid", cid)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();
        return rows.isEmpty() ? new Object[10] : rows.get(0);
    }

    private static BigDecimal bd(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal) return (BigDecimal) o;
        if (o instanceof Number) return BigDecimal.valueOf(((Number) o).doubleValue());
        return BigDecimal.ZERO;
    }

    private static long lng(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number) return ((Number) o).longValue();
        return 0L;
    }
}
