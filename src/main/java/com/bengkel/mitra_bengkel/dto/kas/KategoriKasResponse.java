package com.bengkel.mitra_bengkel.dto.kas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KategoriKasResponse {
    private Long id;
    private String kode;
    private String nama;
    private String arah;
    private String sumber;
    private Boolean isSistem;
    private Boolean isAktif;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
