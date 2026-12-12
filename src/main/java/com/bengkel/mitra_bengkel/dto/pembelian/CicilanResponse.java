package com.bengkel.mitra_bengkel.dto.pembelian;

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
public class CicilanResponse {
    private Long id;
    private LocalDateTime tanggalCicil;
    private BigDecimal nominal;
    private String metodePembayaran;
    private Integer cicilanKe;
    private String keterangan;
    private String status;
    private LocalDateTime cancelledAt;
    private Long cancelledBy;
    private String cancelReason;
}
