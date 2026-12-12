package com.bengkel.mitra_bengkel.dto.pembayaran;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PembayaranDetailResponse {
    private Long id;
    private String metode;
    private Long akunKasId;
    private BigDecimal nominal;
    private BigDecimal nominalDiterima;
    private BigDecimal kembalian;
    private String referensiEksternal;
}
