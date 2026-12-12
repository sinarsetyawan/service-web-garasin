package com.bengkel.mitra_bengkel.dto.userperusahaan;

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
@Schema(description = "DTO untuk response data keanggotaan (membership) user pada perusahaan")
public class UserPerusahaanResponse {

    @Schema(description = "ID keanggotaan", example = "1")
    private Long id;

    @Schema(description = "ID user", example = "1")
    private Long userId;

    @Schema(description = "Nama user", example = "Budi Santoso")
    private String userNama;

    @Schema(description = "Email user", example = "budi@bengkel.com")
    private String userEmail;

    @Schema(description = "ID perusahaan", example = "1")
    private Long perusahaanId;

    @Schema(description = "Nama perusahaan", example = "Bengkel Jaya")
    private String perusahaanNama;

    @Schema(description = "ID cabang", example = "3")
    private Long cabangId;

    @Schema(description = "Nama cabang", example = "Cabang Selatan")
    private String cabangNama;

    @Schema(description = "ID role", example = "2")
    private Long roleId;

    @Schema(description = "Nama role", example = "kasir")
    private String roleNama;

    @Schema(description = "Status keanggotaan (0=nonaktif, 1=aktif)", example = "1")
    private String status;

    @Schema(description = "Tanggal bergabung")
    private LocalDateTime joinedAt;

    @Schema(description = "Tanggal keluar (jika nonaktif)")
    private LocalDateTime leftAt;

    @Schema(description = "Tanggal dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "Tanggal terakhir diupdate")
    private LocalDateTime updatedAt;
}
