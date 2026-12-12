package com.bengkel.mitra_bengkel.dto.pembelian;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CreatePembelianRequest {

    @NotNull(message = "Supplier ID tidak boleh kosong")
    private Long supplierId;

    private BigDecimal diskon;

    private String statusPembelian;

    private String keterangan;

    // Tanggal jatuh tempo (deadline pelunasan) untuk pembelian tempo (cicil).
    // Terpisah dari tanggal pembayaran angsuran (CicilanRequest.tanggalCicil).
    private LocalDateTime jatuhTempo;

    @NotEmpty(message = "Detail pembelian tidak boleh kosong")
    @Valid
    private List<CreatePembelianDetailRequest> details;

    @Valid
    private List<CicilanRequest> cicilan;

    /** Metode bayar saat status lunas (cash/transfer/qris). */
    private String metodeBayar;

    /** Rekening BANK wajib bila transfer/qris. */
    private Long akunKasId;
}
