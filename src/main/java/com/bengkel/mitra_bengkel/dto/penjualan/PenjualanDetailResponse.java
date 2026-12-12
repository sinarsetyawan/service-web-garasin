package com.bengkel.mitra_bengkel.dto.penjualan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PenjualanDetailResponse {
    private Long id;
    private Long barangId;
    private String kodeBarang;
    private String namaBarangSnapshot;
    private Integer jumlah;
    private BigDecimal totalHarga;
    private BigDecimal hargaBarangSnapshot;
}
