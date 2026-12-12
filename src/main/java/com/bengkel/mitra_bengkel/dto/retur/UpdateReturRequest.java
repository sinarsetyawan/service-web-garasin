package com.bengkel.mitra_bengkel.dto.retur;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateReturRequest {

    @NotNull(message = "ID retur tidak boleh kosong")
    private Long id;

    private String alasanRetur;
    private String metodePengembalian;

    /** Rekening tujuan (akun kas BANK) — wajib untuk metode transfer/qris. */
    private Long akunKasId;
    private BigDecimal potonganRetur;
    private BigDecimal persenPotonganRetur;
    private String statusRetur;

    @NotEmpty(message = "Minimal harus ada satu item yang diretur")
    private List<ReturDetailItem> details;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReturDetailItem {

        @NotNull(message = "Detail ID tidak boleh kosong")
        private Long detailId;

        @NotNull(message = "Jumlah retur tidak boleh kosong")
        @PositiveOrZero(message = "Jumlah retur tidak boleh negatif")
        private Integer jumlah;

        private String alasanRetur;
    }
}
