package com.bengkel.mitra_bengkel.dto.pelanggan;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Menautkan identitas pelanggan global yang sudah ada ke perusahaan aktif.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LinkPelangganRequest {

    @NotNull(message = "ID pelanggan tidak boleh kosong")
    @JsonProperty("pelanggan_id")
    private Long pelangganId;
}
