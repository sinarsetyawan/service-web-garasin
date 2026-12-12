package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.AntrianStatus;
import com.bengkel.mitra_bengkel.constant.BookingStatus;
import com.bengkel.mitra_bengkel.dto.dashboard.DashboardStatsResponse;
import com.bengkel.mitra_bengkel.entity.Barang;
import com.bengkel.mitra_bengkel.repository.AntrianRepository;
import com.bengkel.mitra_bengkel.repository.BarangStokRepository;
import com.bengkel.mitra_bengkel.repository.BookingServiceRepository;
import com.bengkel.mitra_bengkel.repository.PembelianRepository;
import com.bengkel.mitra_bengkel.repository.PenjualanRepository;
import com.bengkel.mitra_bengkel.repository.TransaksiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class DashboardService {

    private final TransaksiRepository transaksiRepository;
    private final PenjualanRepository penjualanRepository;
    private final PembelianRepository pembelianRepository;
    private final BarangStokRepository barangStokRepository;
    private final AntrianRepository antrianRepository;
    private final BookingServiceRepository bookingServiceRepository;

    public DashboardStatsResponse getDashboardStats(Long perusahaanId, Long cabangId) {
        LocalDate today = LocalDate.now();

        if (perusahaanId == null || cabangId == null) {
            log.warn("Dashboard: tenant kosong (perusahaanId={}, cabangId={}) — kembalikan stats kosong",
                    perusahaanId, cabangId);
            return emptyStats(today);
        }

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = start.plusDays(1);

        return DashboardStatsResponse.builder()
                .tanggal(today)
                .transaksiServis(buildTransaksiServis(perusahaanId, cabangId, start, end))
                .penjualan(buildPenjualan(perusahaanId, cabangId, start, end))
                .pembelian(buildPembelian(perusahaanId, cabangId, start, end))
                .stokMenipis(buildStokMenipis(perusahaanId, cabangId))
                .antrian(DashboardStatsResponse.AntrianStats.builder()
                        .jumlah(antrianRepository.countByStatusAndDate(
                                perusahaanId, cabangId, AntrianStatus.WAITING, start, end))
                        .build())
                .booking(DashboardStatsResponse.BookingStats.builder()
                        .jumlah(bookingServiceRepository.countByStatusAndDate(
                                perusahaanId, cabangId, BookingStatus.BOOKED, start, end))
                        .build())
                .build();
    }

    private DashboardStatsResponse emptyStats(LocalDate today) {
        return DashboardStatsResponse.builder()
                .tanggal(today)
                .transaksiServis(DashboardStatsResponse.TransaksiServisStats.builder()
                        .jumlahBelumLunas(0L).nominalBelumLunas(BigDecimal.ZERO)
                        .jumlahLunas(0L).nominalLunas(BigDecimal.ZERO)
                        .build())
                .penjualan(DashboardStatsResponse.PenjualanStats.builder()
                        .jumlah(0L).nominal(BigDecimal.ZERO).build())
                .pembelian(DashboardStatsResponse.PembelianStats.builder()
                        .jumlah(0L).nominal(BigDecimal.ZERO).build())
                .stokMenipis(DashboardStatsResponse.StokMenipisStats.builder()
                        .count(0L).items(java.util.Collections.emptyList()).build())
                .antrian(DashboardStatsResponse.AntrianStats.builder().jumlah(0L).build())
                .booking(DashboardStatsResponse.BookingStats.builder().jumlah(0L).build())
                .build();
    }

    private DashboardStatsResponse.TransaksiServisStats buildTransaksiServis(
            Long perusahaanId, Long cabangId, LocalDateTime start, LocalDateTime end) {
        List<Object[]> rows = transaksiRepository.aggregateTodayServisByPembayaran(
                perusahaanId, cabangId, start, end);

        long jumlahBelumLunas = 0L;
        BigDecimal nominalBelumLunas = BigDecimal.ZERO;
        long jumlahLunas = 0L;
        BigDecimal nominalLunas = BigDecimal.ZERO;

        for (Object[] row : rows) {
            String status = (String) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal nominal = (BigDecimal) row[2];
            if ("belum_lunas".equalsIgnoreCase(status)) {
                jumlahBelumLunas = count;
                nominalBelumLunas = nominal != null ? nominal : BigDecimal.ZERO;
            } else if ("lunas".equalsIgnoreCase(status)) {
                jumlahLunas = count;
                nominalLunas = nominal != null ? nominal : BigDecimal.ZERO;
            }
        }

        return DashboardStatsResponse.TransaksiServisStats.builder()
                .jumlahBelumLunas(jumlahBelumLunas)
                .nominalBelumLunas(nominalBelumLunas)
                .jumlahLunas(jumlahLunas)
                .nominalLunas(nominalLunas)
                .build();
    }

    private DashboardStatsResponse.PenjualanStats buildPenjualan(
            Long perusahaanId, Long cabangId, LocalDateTime start, LocalDateTime end) {
        Object[] row = penjualanRepository.aggregateTodayLunas(perusahaanId, cabangId, start, end);
        return DashboardStatsResponse.PenjualanStats.builder()
                .jumlah(extractCount(row))
                .nominal(extractSum(row))
                .build();
    }

    private DashboardStatsResponse.PembelianStats buildPembelian(
            Long perusahaanId, Long cabangId, LocalDateTime start, LocalDateTime end) {
        Object[] row = pembelianRepository.aggregateTodayPembelian(perusahaanId, cabangId, start, end);
        return DashboardStatsResponse.PembelianStats.builder()
                .jumlah(extractCount(row))
                .nominal(extractSum(row))
                .build();
    }

    private DashboardStatsResponse.StokMenipisStats buildStokMenipis(Long perusahaanId, Long cabangId) {
        List<com.bengkel.mitra_bengkel.entity.BarangStok> items =
                barangStokRepository.findLowStock(perusahaanId, cabangId);
        List<DashboardStatsResponse.StokItem> mapped = items.stream()
                .map(bs -> {
                    Barang b = bs.getBarang();
                    return DashboardStatsResponse.StokItem.builder()
                            .id(b.getId())
                            .namaBarang(b.getNamaBarang())
                            .stok(bs.getStok())
                            .stokMinimum(bs.getStokMinimum())
                            .satuan(b.getSatuan() != null ? b.getSatuan().getNamaSatuan() : null)
                            .kategori(b.getKategori() != null ? b.getKategori().getNama() : null)
                            .build();
                })
                .collect(Collectors.toList());
        return DashboardStatsResponse.StokMenipisStats.builder()
                .count(mapped.size())
                .items(mapped)
                .build();
    }

    private long extractCount(Object[] row) {
        if (row == null || row.length == 0 || row[0] == null) return 0L;
        Object first = row[0];
        // Hibernate sometimes wraps in another Object[]
        if (first instanceof Object[]) {
            Object[] inner = (Object[]) first;
            return inner.length > 0 && inner[0] != null ? ((Number) inner[0]).longValue() : 0L;
        }
        return ((Number) first).longValue();
    }

    private BigDecimal extractSum(Object[] row) {
        if (row == null) return BigDecimal.ZERO;
        Object value;
        if (row.length > 0 && row[0] instanceof Object[]) {
            Object[] inner = (Object[]) row[0];
            value = inner.length > 1 ? inner[1] : null;
        } else {
            value = row.length > 1 ? row[1] : null;
        }
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        return new BigDecimal(value.toString());
    }
}
