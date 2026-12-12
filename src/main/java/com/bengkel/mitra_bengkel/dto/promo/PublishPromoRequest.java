package com.bengkel.mitra_bengkel.dto.promo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Permintaan publikasi promo (kirim notifikasi FCM ke pelanggan)")
public class PublishPromoRequest {

    @Schema(description = "Judul notifikasi; kosong = pakai nama promo", example = "Diskon Lebaran 10%")
    private String title;

    @Schema(description = "Isi notifikasi; kosong = pakai deskripsi promo",
            example = "Nikmati diskon 10% untuk semua layanan servis!")
    private String message;
}
