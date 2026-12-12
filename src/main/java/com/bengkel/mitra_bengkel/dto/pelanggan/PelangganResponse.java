package com.bengkel.mitra_bengkel.dto.pelanggan;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PelangganResponse {
    private Long id;

    @JsonProperty("nama_pelanggan")
    private String namaPelanggan;

    @JsonProperty("no_hp")
    private String noHp;
    private String alamat;
    private String email;

    private String status;

    @JsonProperty("membership_status")
    private String membershipStatus;

    @JsonProperty("tanggal_lahir")
    private LocalDate tanggalLahir;

    @JsonProperty("jenis_kelamin")
    private String jenisKelamin;

    @JsonProperty("email_verified")
    private Boolean emailVerified;

    @JsonProperty("last_login_at")
    private LocalDateTime lastLoginAt;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("updated_at")
    private LocalDateTime updatedAt;

    @JsonProperty("kendaraan")
    private List<KendaraanResponse> kendaraan;

    // Hanya diisi sekali saat create pelanggan baru (password sementara + masa berlakunya).
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("temporary_password")
    private String temporaryPassword;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("password_expired_at")
    private LocalDateTime passwordExpiredAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KendaraanResponse {
        private Long id;
        @JsonProperty("nomor_polisi")
        private String nomorPolisi;
        private String merk;
        private String tipe;
        private Integer tahun;
        private String warna;
        @JsonProperty("nomor_rangka")
        private String nomorRangka;
        @JsonProperty("nomor_mesin")
        private String nomorMesin;
        @JsonProperty("kilometer_terakhir")
        private Integer kilometerTerakhir;
        @JsonProperty("daftar_kendaraan_id")
        private Long daftarKendaraanId;
        private String status;
        @JsonProperty("counter_servis")
        private Integer counterServis;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiwayatTransaksiResponse {
        private Long id;
        @JsonProperty("kode_transaksi")
        private String kodeTransaksi;
        @JsonProperty("tanggal_transaksi")
        private String tanggalTransaksi;
        @JsonProperty("jenis_transaksi")
        private String jenisTransaksi;
        @JsonProperty("total_biaya")
        private Double totalBiaya;
        @JsonProperty("status_servis")
        private String statusServis;
        @JsonProperty("status_pembayaran")
        private String statusPembayaran;
        @JsonProperty("nomor_polisi")
        private String nomorPolisi;
        private String keluhan;
        @JsonProperty("metode_bayar")
        private String metodeBayar;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HistoriServiceDetailResponse {
        private Long id;
        @JsonProperty("kode_transaksi")
        private String kodeTransaksi;
        @JsonProperty("tanggal_servis")
        private String tanggalServis;
        @JsonProperty("nomor_polisi")
        private String nomorPolisi;
        @JsonProperty("merk_kendaraan")
        private String merkKendaraan;
        @JsonProperty("tipe_kendaraan")
        private String tipeKendaraan;
        @JsonProperty("km_servis")
        private Integer kmServis;
        private String keluhan;
        private String keterangan;
        @JsonProperty("subtotal_layanan")
        private BigDecimal subtotalLayanan;
        @JsonProperty("subtotal_barang")
        private BigDecimal subtotalBarang;
        private BigDecimal diskon;
        @JsonProperty("diskon_persen")
        private BigDecimal diskonPersen;
        @JsonProperty("promo_id")
        private Long promoId;
        @JsonProperty("promo_kode")
        private String promoKode;
        @JsonProperty("promo_nama")
        private String promoNama;
        @JsonProperty("nominal_promo")
        private BigDecimal nominalPromo;
        @JsonProperty("fee_platform")
        private BigDecimal feePlatform;
        @JsonProperty("pajak_persen")
        private BigDecimal pajakPersen;
        @JsonProperty("nilai_pajak")
        private BigDecimal nilaiPajak;
        @JsonProperty("total_biaya")
        private BigDecimal totalBiaya;
        @JsonProperty("final_total_biaya")
        private BigDecimal finalTotalBiaya;
        private BigDecimal pembulatan;
        @JsonProperty("metode_bayar")
        private String metodeBayar;
        @JsonProperty("nominal_diterima")
        private BigDecimal nominalDiterima;
        private BigDecimal kembalian;
        @JsonProperty("status_servis")
        private String statusServis;
        @JsonProperty("status_pembayaran")
        private String statusPembayaran;
        @JsonProperty("transaksi_layanan")
        private List<TransaksiLayananDetailResponse> transaksiLayanan;
        @JsonProperty("transaksi_barang")
        private List<TransaksiBarangDetailResponse> transaksiBarang;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransaksiLayananDetailResponse {
        private Long id;
        @JsonProperty("nama_layanan")
        private String namaLayanan;
        @JsonProperty("harga_layanan")
        private BigDecimal hargaLayanan;
        @JsonProperty("nama_mekanik")
        private String namaMekanik;
        private String keterangan;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransaksiBarangDetailResponse {
        private Long id;
        @JsonProperty("nama_barang")
        private String namaBarang;
        @JsonProperty("kode_barang")
        private String kodeBarang;
        private String satuan;
        private Integer jumlah;
        @JsonProperty("harga_satuan")
        private BigDecimal hargaSatuan;
        private BigDecimal subtotal;
    }
}