package com.bengkel.mitra_bengkel.dto.pelanggan;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Hasil deteksi identitas pelanggan global saat operator mengetik email/no_hp.
 * Jika {@code ditemukan} true, frontend dapat menampilkan data existing untuk
 * dikonfirmasi lalu menautkannya ke perusahaan aktif lewat endpoint /link.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PelangganLookupResponse {

    private boolean ditemukan;

    @JsonProperty("pelanggan_id")
    private Long pelangganId;

    @JsonProperty("nama_pelanggan")
    private String namaPelanggan;

    private String email;

    @JsonProperty("no_hp")
    private String noHp;

    private String alamat;

    @JsonProperty("sudah_terdaftar_di_perusahaan_ini")
    private boolean sudahTerdaftarDiPerusahaanIni;
}
