package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Detail promo beserta target, rule, dan benefit")
public class PromoResponse {

    private Long id;
    private String kode;
    private String nama;
    private String deskripsi;
    private String promoKind;
    private Long cabangId;
    private String namaCabang;
    private LocalDateTime tanggalMulai;
    private LocalDateTime tanggalSelesai;
    private Integer kuota;
    private Integer kuotaTerpakai;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<PromoTargetDto> targets;
    private List<PromoRuleDto> rules;
    private List<PromoBenefitDto> benefits;
}
