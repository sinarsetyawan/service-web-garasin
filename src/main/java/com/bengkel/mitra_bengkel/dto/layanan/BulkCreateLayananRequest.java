package com.bengkel.mitra_bengkel.dto.layanan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Request impor massal layanan.
 *
 * <p>
 * {@code items} sengaja TIDAK diberi {@code @Valid} — satu baris bermasalah harus
 * muncul sebagai entri laporan, bukan menggagalkan seluruh request. Dua constraint
 * di bawah adalah penjaga tingkat request (UI menerapkan batas yang sama).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk impor massal layanan dari Excel")
public class BulkCreateLayananRequest {

    @NotEmpty(message = "Daftar layanan tidak boleh kosong")
    @Size(max = 500, message = "Maksimal 500 baris per sekali impor")
    @Schema(description = "Daftar layanan yang akan diimpor (maksimal 500 baris)")
    private List<ImportLayananItem> items;
}
