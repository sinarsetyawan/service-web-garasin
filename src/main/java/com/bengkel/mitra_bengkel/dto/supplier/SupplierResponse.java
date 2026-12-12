package com.bengkel.mitra_bengkel.dto.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk response data supplier")
public class SupplierResponse {

    @Schema(description = "ID Supplier", example = "1")
    private Long id;

    @Schema(description = "Kode supplier (2 digit nomor cabang + 3 digit sequence)", example = "01001")
    private String kodeSupplier;

    @Schema(description = "Nama supplier", example = "PT. Berkah Sentosa")
    private String namaSupplier;

    @Schema(description = "Nomor Handphone", example = "081234567890")
    private String noHp;

    @Schema(description = "Email supplier", example = "berkah@sentosa.com")
    private String email;

    @Schema(description = "Alamat lengkap supplier", example = "Jl. Merdeka No 10, Jakarta Raya")
    private String alamat;

    @Schema(description = "Nama kontak person di supplier", example = "Budi Santoso")
    private String namaKontak;

    @Schema(description = "Status supplier (1=aktif, 0=tidak aktif)", example = "1")
    private String status;

    @Schema(description = "Tanggal data dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "Tanggal data terakhir diupdate")
    private LocalDateTime updatedAt;
}
