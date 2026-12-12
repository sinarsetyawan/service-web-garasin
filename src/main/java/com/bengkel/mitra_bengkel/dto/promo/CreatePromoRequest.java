package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk membuat promo baru")
public class CreatePromoRequest {

    @Schema(description = "Kode voucher (opsional)", example = "LEBARAN2026")
    private String kode;

    @NotBlank(message = "Nama promo tidak boleh kosong")
    @Schema(description = "Nama promo", example = "Diskon Lebaran 10%")
    private String nama;

    private String deskripsi;

    @NotBlank(message = "promo_kind tidak boleh kosong")
    @Schema(description = "Klasifikasi promo", example = "PROMOTION")
    private String promoKind;

    @Schema(description = "ID cabang; null = berlaku semua cabang", example = "1")
    private Long cabangId;

    @NotNull(message = "tanggal_mulai tidak boleh kosong")
    private LocalDateTime tanggalMulai;

    @NotNull(message = "tanggal_selesai tidak boleh kosong")
    private LocalDateTime tanggalSelesai;

    @Schema(description = "Kuota maksimal; null = tak terbatas", example = "100")
    private Integer kuota;

    @Schema(description = "Status promo (1=aktif, 0=nonaktif)", example = "1")
    private String status;

    @Valid
    @Builder.Default
    private List<PromoTargetDto> targets = new ArrayList<>();

    @Valid
    @Builder.Default
    private List<PromoRuleDto> rules = new ArrayList<>();

    @Valid
    @Builder.Default
    private List<PromoBenefitDto> benefits = new ArrayList<>();
}
