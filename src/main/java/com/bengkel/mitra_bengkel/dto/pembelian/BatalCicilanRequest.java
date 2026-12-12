package com.bengkel.mitra_bengkel.dto.pembelian;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Request untuk membatalkan (soft-cancel) satu angsuran cicilan pembelian. */
@Data
public class BatalCicilanRequest {

    @NotBlank(message = "Alasan pembatalan tidak boleh kosong")
    private String alasan;
}
