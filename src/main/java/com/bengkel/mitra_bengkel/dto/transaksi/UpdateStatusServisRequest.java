package com.bengkel.mitra_bengkel.dto.transaksi;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

/**
 * Request terbatas untuk mekanik: hanya mengubah status pengerjaan servis
 * ({@code statusServis}) dan keterangan. Tidak menyentuh item/harga/pembayaran.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStatusServisRequest {

    @NotBlank(message = "Status servis tidak boleh kosong")
    private String statusServis;

    private String keterangan;
}
