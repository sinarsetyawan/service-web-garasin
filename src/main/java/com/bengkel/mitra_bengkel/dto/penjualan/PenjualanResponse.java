package com.bengkel.mitra_bengkel.dto.penjualan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PenjualanResponse {
    private Long id;
    private String noFaktur;
    private LocalDateTime tanggalBayar;
    private Long pelangganId;
    private String pelangganNama;
    private String pelangganHp;
    private String pelangganEmail;
    private String pelangganAlamat;
    private BigDecimal totalPenjualan;
    private BigDecimal pembulatan;
    private BigDecimal finalTotal;
    private BigDecimal feePlatform;
    private BigDecimal pajakPersen;
    private BigDecimal nilaiPajak;
    private BigDecimal diskonPersen;
    private BigDecimal diskon;
    // Promo yang diklaim (snapshot)
    private Long promoId;
    private String promoKode;
    private String promoNama;
    private BigDecimal nominalPromo;
    private String metodeBayar;
    private BigDecimal nominalDiterima;
    private BigDecimal subtotalPenjualan;
    private BigDecimal kembalian;
    private String statusPembayaran;
    private String keterangan;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private java.util.List<PenjualanDetailResponse> details;
}
