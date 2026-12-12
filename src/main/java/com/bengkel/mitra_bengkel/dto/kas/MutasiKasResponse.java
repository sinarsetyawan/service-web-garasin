package com.bengkel.mitra_bengkel.dto.kas;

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
public class MutasiKasResponse {
    private Long id;
    private Long akunKasId;
    private String akunKasNama;
    private LocalDateTime tanggal;
    private String arah;
    private BigDecimal nominal;
    private BigDecimal saldoSebelum;
    private BigDecimal saldoSesudah;
    private Long kategoriKasId;
    private String kategoriKasNama;
    private Long pembayaranDetailId;
    private String referensiTipe;
    private Long referensiId;
    private String keterangan;
    private String status;
    private Long reversalOfId;
    private Long createdBy;
    private String createdByNama;
    private LocalDateTime createdAt;
}
