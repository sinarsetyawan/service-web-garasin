package com.bengkel.mitra_bengkel.dto.pembelian;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request untuk membatalkan (soft-cancel) pembelian tempo. Stok dibalik, seluruh
 * angsuran di-CANCELLED, hutang dinolkan, status menjadi "batal" dengan jejak audit.
 */
@Data
public class BatalPembelianRequest {

    @NotBlank(message = "Alasan pembatalan tidak boleh kosong")
    private String alasan;
}
