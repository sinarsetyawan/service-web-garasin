package com.bengkel.mitra_bengkel.service.report;

import com.bengkel.mitra_bengkel.dto.response.TopItemDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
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

/**
 * Laporan ranking (Top-N) yang dihitung live dari data transaksi — bukan dari snapshot report.
 * Top Barang menggabungkan barang dari servis (TransaksiBarang) & penjualan (PenjualanDetail),
 * Top Layanan dihitung dari frekuensi TransaksiLayanan. Semua difilter status 'lunas'.
 */
@Service
@Slf4j
public class ReportTopService {

    @PersistenceContext
    private EntityManager em;

    /** Top barang terjual (gabungan servis + penjualan), urut desc by kuantitas. */
    @Transactional(readOnly = true)
    public List<TopItemDto> topBarang(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end, int limit) {
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.plusDays(1).atStartOfDay();
        boolean allCabang = cabangId == null || cabangId == 0L;

        // Key per barang: id bila ada, selain itu fallback ke nama (barang manual).
        Map<String, TopItemDto> merged = new LinkedHashMap<>();

        // ── Barang dari transaksi servis ──
        String tbJpql = "SELECT tb.barang.id, MAX(tb.namaBarangSnapshot), MAX(tb.namaBarang), " +
                "SUM(tb.jumlah), COALESCE(SUM(tb.hargaBarangSnapshot * tb.jumlah), 0) " +
                "FROM TransaksiBarang tb JOIN tb.transaksi t " +
                "WHERE t.perusahaan.id = :pid " + (allCabang ? "" : "AND t.cabang.id = :cid ") +
                "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                "AND t.statusPembayaran = 'lunas' " +
                "GROUP BY tb.barang.id";
        TypedQuery<Object[]> tbQuery = em.createQuery(tbJpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) tbQuery.setParameter("cid", cabangId);
        for (Object[] row : tbQuery.getResultList()) {
            Long id = (Long) row[0];
            String nama = str(row[1]) != null ? str(row[1]) : str(row[2]);
            accumulate(merged, id, nama, lng(row[3]), bd(row[4]));
        }

        // ── Barang dari penjualan langsung ──
        String pdJpql = "SELECT pd.barang.id, MAX(pd.namaBarangSnapshot), " +
                "SUM(pd.jumlah), COALESCE(SUM(pd.totalHarga), 0) " +
                "FROM PenjualanDetail pd JOIN pd.penjualan p " +
                "WHERE p.perusahaan.id = :pid " + (allCabang ? "" : "AND p.cabang.id = :cid ") +
                "AND p.createdAt >= :start AND p.createdAt < :end " +
                "AND p.statusPembayaran = 'lunas' " +
                "GROUP BY pd.barang.id";
        TypedQuery<Object[]> pdQuery = em.createQuery(pdJpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) pdQuery.setParameter("cid", cabangId);
        for (Object[] row : pdQuery.getResultList()) {
            Long id = (Long) row[0];
            accumulate(merged, id, str(row[1]), lng(row[2]), bd(row[3]));
        }

        return sortAndLimit(merged.values(), limit);
    }

    /** Top layanan tersering, urut desc by frekuensi (jumlah baris layanan). */
    @Transactional(readOnly = true)
    public List<TopItemDto> topLayanan(Long perusahaanId, Long cabangId, LocalDate start, LocalDate end, int limit) {
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.plusDays(1).atStartOfDay();
        boolean allCabang = cabangId == null || cabangId == 0L;

        String jpql = "SELECT tl.layanan.id, MAX(tl.namaLayananSnapshot), " +
                "COUNT(tl.id), COALESCE(SUM(tl.hargaLayananSnapshot), 0) " +
                "FROM TransaksiLayanan tl JOIN tl.transaksi t " +
                "WHERE t.perusahaan.id = :pid " + (allCabang ? "" : "AND t.cabang.id = :cid ") +
                "AND t.tanggalServis >= :start AND t.tanggalServis < :end " +
                "AND t.statusPembayaran = 'lunas' " +
                "GROUP BY tl.layanan.id";
        TypedQuery<Object[]> query = em.createQuery(jpql, Object[].class)
                .setParameter("pid", perusahaanId).setParameter("start", startDt).setParameter("end", endDt);
        if (!allCabang) query.setParameter("cid", cabangId);

        List<TopItemDto> list = new ArrayList<>();
        for (Object[] row : query.getResultList()) {
            list.add(new TopItemDto((Long) row[0], str(row[1]), lng(row[2]), bd(row[3])));
        }
        return sortAndLimit(list, limit);
    }

    // ── helpers ──

    private static void accumulate(Map<String, TopItemDto> merged, Long id, String nama, long qty, BigDecimal nilai) {
        String key = id != null ? "id:" + id : "nm:" + (nama == null ? "" : nama);
        TopItemDto cur = merged.get(key);
        if (cur == null) {
            merged.put(key, new TopItemDto(id, nama != null ? nama : "(Tanpa nama)", qty, nilai));
        } else {
            cur.setQty(cur.getQty() + qty);
            cur.setNilai(cur.getNilai().add(nilai));
        }
    }

    private static List<TopItemDto> sortAndLimit(Iterable<TopItemDto> items, int limit) {
        List<TopItemDto> list = new ArrayList<>();
        items.forEach(list::add);
        list.sort(Comparator.comparingLong(TopItemDto::getQty).reversed()
                .thenComparing(t -> t.getNilai() == null ? BigDecimal.ZERO : t.getNilai(), Comparator.reverseOrder()));
        int safe = Math.max(1, Math.min(limit, 50));
        return list.size() > safe ? new ArrayList<>(list.subList(0, safe)) : list;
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
