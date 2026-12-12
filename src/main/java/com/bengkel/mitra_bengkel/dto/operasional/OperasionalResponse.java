package com.bengkel.mitra_bengkel.dto.operasional;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperasionalResponse {
    private Long id;
    private Integer hari;
    private String namaHari;
    private Boolean isLibur;
    private LocalTime jamBuka;
    private LocalTime jamTutup;
    private Long cabangId;
    private String namaCabang;
    private LocalDateTime createdAt;
}
