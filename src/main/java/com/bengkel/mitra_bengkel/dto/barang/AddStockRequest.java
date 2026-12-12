package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddStockRequest {
    @NotNull(message = "Jumlah tidak boleh kosong")
    @Positive(message = "Jumlah harus lebih dari 0")
    private Integer jumlah;
    
    @NotNull(message = "Harga beli tidak boleh kosong")
    @Positive(message = "Harga beli harus lebih dari 0")
    private Integer hargaBeli;
    
    @NotBlank(message = "Supplier tidak boleh kosong")
    private String supplier;
    
    @NotNull(message = "Tanggal masuk tidak boleh kosong")
    private LocalDate tanggalMasuk;
    
    private String keterangan;
}