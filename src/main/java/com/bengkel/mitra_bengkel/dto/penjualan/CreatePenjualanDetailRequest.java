package com.bengkel.mitra_bengkel.dto.penjualan;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreatePenjualanDetailRequest {

    @NotNull(message = "Barang ID tidak boleh kosong")
    private Long barangId;

    @NotNull(message = "Jumlah tidak boleh kosong")
    @Min(value = 1, message = "Jumlah minimal 1")
    private Integer jumlah;
}
