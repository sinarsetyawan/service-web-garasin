package com.bengkel.mitra_bengkel.dto.kuota;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KuotaAntrianResponse {
    private Long id;
    private Long cabangId;
    private String namaCabang;
    private String kodeCabang;
    private Integer kuotaOnline;
    private Integer kuotaWalkin;
    private Boolean forceWalkin;
    private Long usageOnline;
    private Long usageWalkin;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
