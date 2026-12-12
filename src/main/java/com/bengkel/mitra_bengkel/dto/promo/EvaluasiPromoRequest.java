package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Permintaan evaluasi promo atas keranjang transaksi")
public class EvaluasiPromoRequest {

    @Schema(description = "ID pelanggan (opsional)", example = "10")
    private Long pelangganId;

    @Schema(description = "Kode voucher untuk dievaluasi spesifik (opsional)", example = "LEBARAN2026")
    private String kode;

    @Valid
    @Builder.Default
    @Schema(description = "Item dalam keranjang")
    private List<Item> items = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Satu baris item keranjang")
    public static class Item {

        @NotBlank(message = "targetType item tidak boleh kosong")
        @Schema(description = "SERVICE atau PRODUCT", example = "SERVICE")
        private String targetType;

        @Schema(description = "ID layanan/barang", example = "5")
        private Long refId;

        @NotNull(message = "qty tidak boleh kosong")
        @Schema(description = "Jumlah item", example = "1")
        private Integer qty;

        @NotNull(message = "harga tidak boleh kosong")
        @Schema(description = "Harga satuan", example = "150000")
        private BigDecimal harga;
    }
}
