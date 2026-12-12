package com.bengkel.mitra_bengkel.service.report;

import com.bengkel.mitra_bengkel.dto.response.PerformaGudangDto;
import com.bengkel.mitra_bengkel.dto.response.PerformaKasirDto;
import com.bengkel.mitra_bengkel.dto.response.PerformaMekanikDto;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Laporan performa per role (mekanik / kasir / gudang) yang dihitung live dari
 * data transaksi & stok — meniru pola {@link ReportTopService}. Konvensi
 * cabangId == null/0 berarti gabungan seluruh cabang, rentang tanggal
 * [start, end+1) pada awal hari.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PerformaService {

    @PersistenceContext
    private EntityManager em;

    private final UserRepository userRepository;

    // ── Mekanik ─────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<PerformaMekanikDto> mekanikPerforma(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end) {
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.plusDays(1).atStartOfDay();
        boolean allCabang = cabangId == null || cabangId == 0L;

        String jpql = "SELECT tlm.mekanik.id, MAX(tlm.mekanik.kodeMekanik), MAX(tlm.mekanik.user.nama), COUNT(DISTINCT tlm.transaksiLayanan.id), " +
                "COALESCE(SUM(tlm.transaksiLayanan.durasiLayananSnapshot), 0), COALESCE(SUM(tlm.transaksiLayanan.hargaLayananSnapshot), 0) " +
                "FROM TransaksiLayananMekanik tlm JOIN tlm.transaksiLayanan tl JOIN tl.transaksi t " +
                "WHERE t.perusahaan.id = :pid " + (allCabang ? "" : "AND t.cabang.id = :cid ") +
                "AND t.statusServis = 'selesai' " +
                "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                "GROUP BY tlm.mekanik.id";
        TypedQuery<Object[]> q = em.createQuery(jpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) q.setParameter("cid", cabangId);

        List<PerformaMekanikDto> list = new ArrayList<>();
        for (Object[] row : q.getResultList()) {
            list.add(new PerformaMekanikDto((Long) row[0], str(row[1]), str(row[2]), lng(row[3]), lng(row[4]), bd(row[5])));
        }
        list.sort(Comparator.comparingLong(PerformaMekanikDto::getTotalDurasiMenit).reversed());
        return list;
    }

    // ── Kasir (servis + penjualan, lunas, per created_by) ───────────────────
    @Transactional(readOnly = true)
    public List<PerformaKasirDto> kasirPerforma(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end) {
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.plusDays(1).atStartOfDay();
        boolean allCabang = cabangId == null || cabangId == 0L;

        Map<Long, PerformaKasirDto> merged = new LinkedHashMap<>();

        // Servis
        String servisJpql = "SELECT t.createdBy, COUNT(t.id), COALESCE(SUM(t.finalTotalBiaya), 0) " +
                "FROM Transaksi t WHERE t.perusahaan.id = :pid " + (allCabang ? "" : "AND t.cabang.id = :cid ") +
                "AND t.statusPembayaran = 'lunas' AND t.createdBy IS NOT NULL " +
                "AND t.tanggalBayar >= :start AND t.tanggalBayar < :end " +
                "GROUP BY t.createdBy";
        TypedQuery<Object[]> sq = em.createQuery(servisJpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) sq.setParameter("cid", cabangId);
        for (Object[] row : sq.getResultList()) {
            PerformaKasirDto d = kasirOf(merged, (Long) row[0]);
            d.setJumlahServis(lng(row[1]));
            d.setNilaiServis(bd(row[2]));
        }

        // Penjualan langsung
        String jualJpql = "SELECT p.createdBy, COUNT(p.id), COALESCE(SUM(p.finalTotal), 0) " +
                "FROM Penjualan p WHERE p.perusahaan.id = :pid " + (allCabang ? "" : "AND p.cabang.id = :cid ") +
                "AND p.statusPembayaran = 'lunas' AND p.createdBy IS NOT NULL " +
                "AND p.tanggalBayar >= :start AND p.tanggalBayar < :end " +
                "GROUP BY p.createdBy";
        TypedQuery<Object[]> jq = em.createQuery(jualJpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) jq.setParameter("cid", cabangId);
        for (Object[] row : jq.getResultList()) {
            PerformaKasirDto d = kasirOf(merged, (Long) row[0]);
            d.setJumlahPenjualan(lng(row[1]));
            d.setNilaiPenjualan(bd(row[2]));
        }

        resolveNames(merged);

        List<PerformaKasirDto> list = new ArrayList<>(merged.values());
        for (PerformaKasirDto d : list) {
            d.setTotalTransaksi(d.getJumlahServis() + d.getJumlahPenjualan());
            d.setTotalNilai(d.getNilaiServis().add(d.getNilaiPenjualan()));
        }
        list.sort(Comparator.comparing(PerformaKasirDto::getTotalNilai, Comparator.reverseOrder()));
        return list;
    }

    // ── Gudang (pergerakan stok per created_by) ─────────────────────────────
    @Transactional(readOnly = true)
    public List<PerformaGudangDto> gudangPerforma(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end) {
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.plusDays(1).atStartOfDay();
        boolean allCabang = cabangId == null || cabangId == 0L;

        String jpql = "SELECT sl.createdBy, " +
                "COALESCE(SUM(CASE WHEN sl.tipe = 'IN' THEN ABS(sl.jumlah) ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN sl.tipe = 'OUT' THEN ABS(sl.jumlah) ELSE 0 END), 0), " +
                "COALESCE(SUM(CASE WHEN sl.referensiTipe = 'ADJUSTMENT' THEN 1 ELSE 0 END), 0) " +
                "FROM StokLog sl WHERE sl.perusahaan.id = :pid " + (allCabang ? "" : "AND sl.cabang.id = :cid ") +
                "AND sl.createdBy IS NOT NULL " +
                "AND sl.createdAt >= :start AND sl.createdAt < :end " +
                "GROUP BY sl.createdBy";
        TypedQuery<Object[]> q = em.createQuery(jpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) q.setParameter("cid", cabangId);

        Map<Long, PerformaGudangDto> byUser = new LinkedHashMap<>();
        for (Object[] row : q.getResultList()) {
            Long userId = (Long) row[0];
            byUser.put(userId, new PerformaGudangDto(userId, null, lng(row[1]), lng(row[2]), lng(row[3])));
        }
        resolveGudangNames(byUser);

        List<PerformaGudangDto> list = new ArrayList<>(byUser.values());
        list.sort(Comparator.comparingLong(PerformaGudangDto::getTotalKeluar).reversed());
        return list;
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private static PerformaKasirDto kasirOf(Map<Long, PerformaKasirDto> merged, Long userId) {
        return merged.computeIfAbsent(userId, id ->
                new PerformaKasirDto(id, null, 0, BigDecimal.ZERO, 0, BigDecimal.ZERO, 0, BigDecimal.ZERO));
    }

    private void resolveNames(Map<Long, PerformaKasirDto> merged) {
        Map<Long, String> names = userNames(merged.keySet());
        merged.forEach((id, d) -> d.setNama(names.getOrDefault(id, "User #" + id)));
    }

    private void resolveGudangNames(Map<Long, PerformaGudangDto> byUser) {
        Map<Long, String> names = userNames(byUser.keySet());
        byUser.forEach((id, d) -> d.setNama(names.getOrDefault(id, "User #" + id)));
    }

    private Map<Long, String> userNames(Set<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return userRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(User::getId,
                        u -> u.getNama() != null ? u.getNama() : u.getEmail()));
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    private static long lng(Object o) {
        return o instanceof Number ? ((Number) o).longValue() : 0L;
    }

    private static BigDecimal bd(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal) return (BigDecimal) o;
        if (o instanceof Number) return BigDecimal.valueOf(((Number) o).doubleValue());
        return BigDecimal.ZERO;
    }
}
