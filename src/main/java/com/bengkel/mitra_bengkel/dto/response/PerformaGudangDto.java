package com.bengkel.mitra_bengkel.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Baris performa staf gudang (atribusi via created_by) pada rentang tanggal:
 * total kuantitas barang masuk, keluar, dan jumlah penyesuaian (stok opname).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PerformaGudangDto {
    private Long userId;
    private String nama;
    private long totalMasuk;
    private long totalKeluar;
    private long jumlahPenyesuaian;
}
