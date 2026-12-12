package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

/**
 * DTO untuk mengubah field MASTER barang saja (halaman Master Barang).
 * Sengaja TIDAK memuat field cabang (stok, stokMinimum, lokasiRak, override harga)
 * agar validasi tidak menuntut data cabang yang bukan urusan master.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk mengupdate master barang (tanpa field stok/cabang)")
public class UpdateMasterBarangRequest {

    @NotNull(message = "ID Barang tidak boleh kosong")
    @Schema(description = "ID barang", example = "1")
    private Long id;

    @NotBlank(message = "Nama barang tidak boleh kosong")
    @Schema(description = "Nama barang", example = "Oli Mesin")
    private String namaBarang;

    @NotNull(message = "Kategori tidak boleh kosong")
    @Schema(description = "ID Kategori barang", example = "1")
    private Long kategoriId;

    @NotNull(message = "ID Satuan tidak boleh kosong")
    @Schema(description = "ID Satuan barang", example = "1")
    private Long satuanId;

    @NotNull(message = "Harga beli tidak boleh kosong")
    @PositiveOrZero(message = "Harga beli tidak boleh negatif")
    @Schema(description = "Harga beli master", example = "50000.00")
    private BigDecimal hargaBeli;

    @NotNull(message = "Harga jual tidak boleh kosong")
    @PositiveOrZero(message = "Harga jual tidak boleh negatif")
    @Schema(description = "Harga jual master", example = "75000.00")
    private BigDecimal hargaJual;

    @Schema(description = "ID Supplier", example = "1")
    private Long supplierId;

    @Schema(description = "Deskripsi barang", example = "Oli mesin berkualitas tinggi")
    private String deskripsi;

    @Schema(description = "Status master barang", example = "AKTIF")
    private String status;

    @Schema(description = "Apakah barang ini perlu reminder servis", example = "true")
    private Boolean isReminder;

    @Schema(description = "Interval penggantian dalam KM", example = "5000")
    private Integer intervalKm;

    @Schema(description = "Interval penggantian dalam bulan", example = "36")
    private Integer intervalBulan;

    @Schema(description = "Daftar barcode pabrik (opsional). Elemen pertama menjadi barcode utama.", example = "[\"8991234567890\"]")
    private List<String> barcodes;
}
