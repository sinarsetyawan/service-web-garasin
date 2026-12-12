package com.bengkel.mitra_bengkel.dto.transaksibarang;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk response detail barang per transaksi")
public class TransaksiBarangResponse {

    @Schema(description = "ID TransaksiBarang", example = "1")
    private Long id;

    @Schema(description = "ID barang", example = "3")
    private Long idBarang;

    @Schema(description = "Nama barang", example = "Oli Mesin 1L")
    private String namaBarang;

    @Schema(description = "Kode barang", example = "BRG-001")
    private String kodeBarang;

    @Schema(description = "Satuan barang", example = "Liter")
    private String satuan;

    @Schema(description = "Jumlah barang", example = "5")
    private Integer jumlah;

    @Schema(description = "Harga satuan barang", example = "50000.00")
    private BigDecimal hargaSatuan;

    @Schema(description = "Harga jual barang", example = "50000.00")
    private BigDecimal hargaJual;

    @Schema(description = "Total harga (harga satuan x jumlah)", example = "250000.00")
    private BigDecimal totalHarga;

    @Schema(description = "ID transaksi induk", example = "10")
    private Long idTransaksi;

    @Schema(description = "Kode transaksi induk", example = "TRX-0001")
    private String kodeTransaksi;

    @Schema(description = "Tanggal keluar barang (tanggal servis transaksi)")
    private LocalDateTime tanggalKeluar;

    @Schema(description = "Keterangan transaksi")
    private String keterangan;
}
