package com.bengkel.mitra_bengkel.dto.dashboard;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {

    private LocalDate tanggal;

    @JsonProperty("transaksi_servis")
    private TransaksiServisStats transaksiServis;

    private PenjualanStats penjualan;

    private PembelianStats pembelian;

    @JsonProperty("stok_menipis")
    private StokMenipisStats stokMenipis;

    private AntrianStats antrian;

    private BookingStats booking;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransaksiServisStats {
        @JsonProperty("jumlah_belum_lunas")
        private long jumlahBelumLunas;
        @JsonProperty("nominal_belum_lunas")
        private BigDecimal nominalBelumLunas;
        @JsonProperty("jumlah_lunas")
        private long jumlahLunas;
        @JsonProperty("nominal_lunas")
        private BigDecimal nominalLunas;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PenjualanStats {
        private long jumlah;
        private BigDecimal nominal;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PembelianStats {
        private long jumlah;
        private BigDecimal nominal;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AntrianStats {
        private long jumlah;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BookingStats {
        private long jumlah;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StokMenipisStats {
        private long count;
        private List<StokItem> items;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StokItem {
        private Long id;
        @JsonProperty("nama_barang")
        private String namaBarang;
        private Integer stok;
        @JsonProperty("stok_minimum")
        private Integer stokMinimum;
        private String satuan;
        private String kategori;
    }
}
