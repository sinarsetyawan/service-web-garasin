package com.bengkel.mitra_bengkel.dto.operasional;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperasionalKhususResponse {
    private Long id;
    private LocalDate tanggal;
    private String keterangan;
    private Long cabangId;
    private String namaCabang;
    private LocalDateTime createdAt;
}
