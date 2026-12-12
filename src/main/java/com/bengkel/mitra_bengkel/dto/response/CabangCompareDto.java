package com.bengkel.mitra_bengkel.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data perbandingan time-series antar cabang untuk grafik laporan.
 * Tiap {@link CabangCompareSeries} = satu cabang dengan deret titik per periode.
 */
public final class CabangCompareDto {

    private CabangCompareDto() {
    }

    /** Satu titik periode (bulan "YYYY-MM" atau tahun "YYYY"). */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CabangComparePoint {
        private String periode;
        private BigDecimal pendapatan; // pendapatanTotal
        private Integer kendaraan;     // jumlahTransaksiServis
    }

    /** Satu seri (satu cabang) berisi deret titik per periode. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CabangCompareSeries {
        private Long cabangId;
        private String namaCabang;
        private List<CabangComparePoint> points;
    }
}
