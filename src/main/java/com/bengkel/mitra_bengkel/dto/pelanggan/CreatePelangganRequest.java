package com.bengkel.mitra_bengkel.dto.pelanggan;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePelangganRequest {
    @NotBlank(message = "Nama pelanggan tidak boleh kosong")
    @JsonProperty("nama_pelanggan")
    private String namaPelanggan;

    @NotBlank(message = "Nomor telepon tidak boleh kosong")
    // @Pattern(regexp = "^[0-9+\-\s()]+$", message = "Format nomor telepon tidak
    // valid")
    @JsonProperty("no_hp")
    private String noHp;

    private String alamat;
    private String email;

    @JsonProperty("tanggal_lahir")
    private LocalDate tanggalLahir;

    @JsonProperty("jenis_kelamin")
    private String jenisKelamin;

    private List<CreateKendaraanPelangganRequest> kendaraan;
}