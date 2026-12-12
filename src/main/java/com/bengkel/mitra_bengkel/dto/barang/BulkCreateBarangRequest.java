package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Request impor massal barang.
 *
 * <p>
 * Perhatikan {@code items} sengaja TIDAK diberi {@code @Valid} — validasi tidak
 * boleh mengalir ke tiap baris, karena satu baris bermasalah harus muncul sebagai
 * entri laporan, bukan menggagalkan seluruh request. Dua constraint di bawah adalah
 * penjaga tingkat request (UI menerapkan batas yang sama sebelum mengirim).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk impor massal barang dari Excel")
public class BulkCreateBarangRequest {

    @NotEmpty(message = "Daftar barang tidak boleh kosong")
    @Size(max = 500, message = "Maksimal 500 baris per sekali impor")
    @Schema(description = "Daftar barang yang akan diimpor (maksimal 500 baris)")
    private List<ImportBarangItem> items;
}
