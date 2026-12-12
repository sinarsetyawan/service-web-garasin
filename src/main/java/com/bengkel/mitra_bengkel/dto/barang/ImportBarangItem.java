package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

/**
 * Satu baris payload impor massal barang.
 *
 * <p>
 * <b>Sengaja TANPA anotasi jakarta.validation.</b> Masalah pada satu baris harus
 * menjadi satu entri di laporan impor, bukan HTTP 400 untuk seluruh request.
 * Menambahkan {@code @NotBlank}/{@code @NotNull} di sini (dikombinasikan dengan
 * {@code @Valid} pada daftarnya) akan merusak kontrak itu — validasi per baris
 * dilakukan di {@code BarangImportProcessor}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Satu baris data barang pada impor massal")
public class ImportBarangItem {

    @Schema(description = "Nomor baris di file Excel (baris header = 1), dikembalikan apa adanya di laporan", example = "2")
    private Integer rowNumber;

    @Schema(description = "Nama barang", example = "Oli Mesin 10W-40")
    private String namaBarang;

    @Schema(description = "ID Kategori barang, sudah di-resolve dari nama di sisi klien", example = "1")
    private Long kategoriId;

    @Schema(description = "ID Satuan barang, sudah di-resolve dari nama/kode di sisi klien", example = "1")
    private Long satuanId;

    @Schema(description = "Harga beli master; kosong dianggap 0", example = "50000.00")
    private BigDecimal hargaBeli;

    @Schema(description = "Harga jual master; kosong dianggap 0", example = "75000.00")
    private BigDecimal hargaJual;

    @Schema(description = "ID Supplier (opsional), sudah di-resolve dari kode/nama di sisi klien", example = "1")
    private Long supplierId;

    @Schema(description = "Deskripsi barang (opsional)")
    private String deskripsi;

    @Schema(description = "Interval penggantian dalam KM (opsional)", example = "5000")
    private Integer intervalKm;

    @Schema(description = "Interval penggantian dalam bulan (opsional)", example = "36")
    private Integer intervalBulan;

    @Schema(description = "Aktifkan reminder servis; kosong = diturunkan dari ada/tidaknya interval")
    private Boolean isReminder;

    @Schema(description = "Daftar barcode pabrik (opsional). Elemen pertama menjadi barcode utama.", example = "[\"8991234567890\"]")
    private List<String> barcodes;

    @Schema(description = "Stok awal khusus cabang (opsional; kosong dianggap 0)", example = "10")
    private Integer stok;

    @Schema(description = "Stok minimum khusus cabang (opsional; kosong dianggap 0)", example = "5")
    private Integer stokMinimum;

    @Schema(description = "Lokasi rak khusus cabang (opsional)", example = "A1-B2")
    private String lokasiRak;
}
