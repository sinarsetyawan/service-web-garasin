package com.bengkel.mitra_bengkel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DaftarKendaraanResponse {
    private Long id;
    private String merk;
    private String tipe;
    private String status;
    private LocalDateTime createdAt;
}
