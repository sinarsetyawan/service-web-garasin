package com.bengkel.mitra_bengkel.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Event dipublish setiap kali ada perubahan transaksi yang memengaruhi
 * agregasi laporan (Transaksi, Penjualan, Pembelian, Retur, TransaksiRefund).
 *
 * Listener async akan me-recompute row daily_report untuk tiap tanggal
 * di {@code tanggalAffected}.
 */
@Data
@Builder
@AllArgsConstructor
public class ReportRecomputeEvent {

    private Long perusahaanId;
    private Long cabangId;
    private Set<LocalDate> tanggalAffected;

    public static ReportRecomputeEvent of(Long perusahaanId, Long cabangId, LocalDate tanggal) {
        Set<LocalDate> dates = new LinkedHashSet<>();
        if (tanggal != null) dates.add(tanggal);
        return new ReportRecomputeEvent(perusahaanId, cabangId, dates);
    }

    public static ReportRecomputeEvent of(Long perusahaanId, Long cabangId, Collection<LocalDate> tanggalList) {
        Set<LocalDate> dates = new LinkedHashSet<>();
        if (tanggalList != null) {
            for (LocalDate d : tanggalList) {
                if (d != null) dates.add(d);
            }
        }
        return new ReportRecomputeEvent(perusahaanId, cabangId, dates);
    }

    public static ReportRecomputeEvent of(Long perusahaanId, Long cabangId, LocalDate... tanggalArr) {
        Set<LocalDate> dates = new LinkedHashSet<>();
        if (tanggalArr != null) {
            for (LocalDate d : tanggalArr) {
                if (d != null) dates.add(d);
            }
        }
        return new ReportRecomputeEvent(perusahaanId, cabangId, dates);
    }
}
