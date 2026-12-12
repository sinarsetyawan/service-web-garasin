package com.bengkel.mitra_bengkel.dto.pembayaran;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PembayaranResponse {
    private Long id;
    private String kode;
    private String referensiTipe;
    private Long referensiId;
    private String arah;
    private BigDecimal totalTagihan;
    private BigDecimal totalDibayar;
    private String status;
    private LocalDateTime tanggalBayar;
    private String keterangan;
    private LocalDateTime createdAt;
    private List<PembayaranDetailResponse> details;
}
