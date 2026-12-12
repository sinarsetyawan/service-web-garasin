package com.bengkel.mitra_bengkel.dto.mekanik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MekanikResponse {
    private Long id;
    private String kodeMekanik;
    private String nama;
    private String noHp;
    private String email;
    private String spesialisasi;
    private String pengalaman;
    private String alamat;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** Cabang tempat mekanik ditempatkan (membership aktif). */
    private List<Long> cabangIds;
}
