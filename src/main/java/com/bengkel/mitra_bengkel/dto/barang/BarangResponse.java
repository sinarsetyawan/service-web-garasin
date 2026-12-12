package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BarangResponse {
    private Long id;
    // Nama efektif di cabang aktif (override cabang bila ada, jika tidak nama master).
    private String namaBarang;
    private String namaBarangMaster;
    private String namaOverride;
    private String kodeBarang;
    private Long kategoriId;
    private String kategoriNama;
    private Long satuanId;
    private String satuanNama;

    private Integer stok;
    private Integer stokMinimum;
    private String lokasiRak;
    // Harga efektif di cabang aktif (override cabang bila ada, jika tidak harga master).
    private BigDecimal hargaBeli;
    private BigDecimal hargaJual;
    // Harga default master + nilai override cabang (untuk kebutuhan form).
    private BigDecimal hargaBeliMaster;
    private BigDecimal hargaJualMaster;
    private BigDecimal hargaBeliOverride;
    private BigDecimal hargaJualOverride;
    private Long supplierId;
    private String supplierNama;
    private String deskripsi;
    private String status;
    private Boolean isReminder;
    private Integer intervalKm;
    private Integer intervalBulan;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Daftar barcode pabrik; elemen pertama = barcode utama (dipakai cetak label).
    private List<String> barcodes;

    // Apakah master ini punya baris barang_stok AKTIF di cabang aktif.
    // Dipakai halaman Master Barang untuk menandai barang yang belum aktif di cabang.
    private Boolean aktifDiCabangIni;

    // Status barang_stok di cabang aktif ("AKTIF"/"NON_AKTIF"; null bila belum ada baris).
    // Dipakai halaman Data Barang untuk badge status cabang (terpisah dari status master).
    private String statusCabang;
}