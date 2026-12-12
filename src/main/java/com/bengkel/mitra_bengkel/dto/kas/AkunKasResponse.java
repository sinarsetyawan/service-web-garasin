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
public class AkunKasResponse {
    private Long id;
    private String kode;
    private String nama;
    private String tipe;
    private String nomorRekening;
    private String atasNama;
    private BigDecimal saldoAwal;
    private BigDecimal saldoBerjalan;
    private Boolean isDefault;
    private Boolean isAktif;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
