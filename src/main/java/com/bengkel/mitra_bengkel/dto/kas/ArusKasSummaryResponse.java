package com.bengkel.mitra_bengkel.dto.kas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArusKasSummaryResponse {
    private BigDecimal totalMasuk;
    private BigDecimal totalKeluar;
    private BigDecimal arusBersih;
    private BigDecimal totalSaldoKas;   // agregat akun tipe KAS
    private BigDecimal totalSaldoBank;  // agregat akun tipe BANK
    private List<AkunKasResponse> saldoPerAkun;
}
