package com.bengkel.mitra_bengkel.dto.pembelian;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PembelianDetailResponse {
    private Long id;
    private Long barangId;
    private String namaBarangSnapshot;
    private String kodeBarang;
    private BigDecimal hargaBeli;
    private Integer jumlah;
    private BigDecimal subtotal;
    private BigDecimal hargaBarangSnapshot;
    private String satuan;
}
