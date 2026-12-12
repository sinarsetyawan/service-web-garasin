package com.bengkel.mitra_bengkel.dto.transaksi;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTransaksiRequest {

    @NotNull(message = "ID pelanggan tidak boleh kosong")
    private Long pelangganId;

    @NotNull(message = "ID kendaraan tidak boleh kosong")
    private Long kendaraanId;

    @NotEmpty(message = "Minimal harus ada satu layanan")
    private List<CreateTransaksiLayananItem> layanan;

    private List<CreateTransaksiBarangItem> barang;

    @PositiveOrZero(message = "Diskon tidak boleh negatif")
    private BigDecimal diskon;

    @PositiveOrZero(message = "Diskon persen tidak boleh negatif")
    private BigDecimal diskonPersen;

    private String metodeBayar;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;

    private BigDecimal nominalDiterima;

    private String statusServis;

    private String statusPembayaran;

    private String keterangan;

    private Integer kmServis;

    private String keluhan;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @io.swagger.v3.oas.annotations.media.Schema(name = "CreateTransaksiLayananItem")
    public static class CreateTransaksiLayananItem {

        /**
         * Tipe layanan: "master" = ambil dari data layanan terdaftar,
         * "manual" = definisikan nama dan harga secara bebas.
         * Default: "master"
         */
        private String type; // "master" | "manual"

        // Wajib diisi jika type = "master"
        private Long layananId;

        // Wajib diisi jika type = "manual"
        private String namaLayanan;

        // Harga layanan; jika type = "master" dan diisi, akan override harga dari master.
        // Jika type = "manual", field ini wajib diisi.
        private BigDecimal harga;

        // Durasi proses layanan dalam menit. Untuk type = "master" diambil dari master
        // jika tidak diisi; untuk type = "manual" bersifat opsional (default 0).
        private Integer durasi;

        @NotEmpty(message = "Minimal satu mekanik wajib dipilih")
        private List<Long> mekanikIds;

        /** @deprecated gunakan mekanikIds */
        private Long mekanikId;

        private String keterangan;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @io.swagger.v3.oas.annotations.media.Schema(name = "CreateTransaksiBarangItem")
    public static class CreateTransaksiBarangItem {

        @NotNull(message = "ID barang tidak boleh kosong")
        private Long barangId;

        @NotNull(message = "Jumlah tidak boleh kosong")
        @PositiveOrZero(message = "Jumlah tidak boleh negatif")
        private Integer jumlah;
    }
}