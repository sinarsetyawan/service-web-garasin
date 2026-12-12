package com.bengkel.mitra_bengkel.dto.kategori_barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KategoriBarangResponse {
    private Long id;
    private String nama;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
