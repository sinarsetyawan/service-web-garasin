package com.bengkel.mitra_bengkel.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingLayananItemResponse {
    private Long layananId;
    private String kodeLayanan;
    private String namaLayanan;
    private BigDecimal hargaLayanan;
    private Integer durasi;
}
