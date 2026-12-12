package com.bengkel.mitra_bengkel.dto.pelanggan;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateKendaraanPelangganRequest {

    @NotNull(message = "ID Daftar Kendaraan tidak boleh kosong")
    @JsonProperty("daftar_kendaraan_id")
    private Long daftarKendaraanId;

    @NotBlank(message = "Nomor Polisi tidak boleh kosong")
    @JsonProperty("nomor_polisi")
    private String nomorPolisi;

    private Integer tahun;

    private String warna;

    @JsonProperty("nomor_rangka")
    private String nomorRangka;

    @JsonProperty("nomor_mesin")
    private String nomorMesin;

    @JsonProperty("kilometer_terakhir")
    private Integer kilometerTerakhir;
}
