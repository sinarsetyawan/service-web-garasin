package com.bengkel.mitra_bengkel.dto.transaksi;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTransaksiRequest {

    @NotNull(message = "ID transaksi tidak boleh kosong")
    private Long id;

    private Long pelangganId;

    private Long kendaraanId;

    private List<CreateTransaksiRequest.CreateTransaksiLayananItem> layanan;

    private List<CreateTransaksiRequest.CreateTransaksiBarangItem> barang;

    private BigDecimal diskon;

    private BigDecimal diskonPersen;

    private String metodeBayar;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;

    private BigDecimal nominalDiterima;

    private String statusServis;

    private String statusPembayaran;

    private String keterangan;

    private Integer kmServis;

    private String keluhan;
}
