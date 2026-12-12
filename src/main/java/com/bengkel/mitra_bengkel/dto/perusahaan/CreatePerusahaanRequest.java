package com.bengkel.mitra_bengkel.dto.perusahaan;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePerusahaanRequest {

    @NotBlank(message = "Nama perusahaan tidak boleh kosong")
    @JsonProperty("nama_perusahaan")
    private String namaPerusahaan;

    private String alamat;
    private String telepon;

    @JsonProperty("email_owner")
    private String emailOwner;

    private String logo; // base64 data URL
}
