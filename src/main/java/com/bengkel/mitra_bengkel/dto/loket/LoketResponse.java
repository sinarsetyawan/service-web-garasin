package com.bengkel.mitra_bengkel.dto.loket;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk response data loket")
public class LoketResponse {

    private Long id;

    @JsonProperty("nomor_loket")
    private Integer nomorLoket;

    @JsonProperty("cabang_id")
    private Long cabangId;

    @JsonProperty("nama_cabang")
    private String namaCabang;

    @JsonProperty("kode_cabang")
    private String kodeCabang;

    private String status;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;
}
