package com.bengkel.mitra_bengkel.dto.tagihan_platform;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TagihanAggregation {
    private Long cabangId;
    private String statusPembayaran;
    private Long jumlahTransaksi;
    private BigDecimal totalPembayaran;
    private BigDecimal totalFeePlatform;
}
