package com.bengkel.mitra_bengkel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MasterDataResponse {

    private Long id;
    private Long perusahaanId;
    private String key;
    private String value;
    private String description;
    private Integer is_active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}