package com.bengkel.mitra_bengkel.dto.loket;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request membuat / mengubah loket")
public class CreateLoketRequest {

    @NotNull(message = "Nomor loket tidak boleh kosong")
    @JsonProperty("nomor_loket")
    @Schema(description = "Nomor loket", example = "1")
    private Integer nomorLoket;

    @NotNull(message = "Cabang tidak boleh kosong")
    @JsonProperty("cabang_id")
    @Schema(description = "ID cabang", example = "1")
    private Long cabangId;

    @Schema(description = "Status loket (1=aktif, 0=nonaktif)", example = "1")
    private String status;
}
