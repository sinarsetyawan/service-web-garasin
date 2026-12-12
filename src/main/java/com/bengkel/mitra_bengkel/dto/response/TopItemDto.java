package com.bengkel.mitra_bengkel.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Baris ranking untuk laporan Top Barang Terjual / Top Layanan Tersering.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopItemDto {
    private Long id;          // id barang / layanan (boleh null bila master sudah dihapus)
    private String nama;      // nama snapshot
    private long qty;         // total kuantitas barang terjual / frekuensi layanan dilakukan
    private BigDecimal nilai; // total nilai rupiah (info sekunder)
}
