package com.bengkel.mitra_bengkel.dto.user;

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
@Schema(description = "DTO untuk response data user (manajemen)")
public class UserManagementResponse {

    @Schema(description = "ID user", example = "1")
    private Long id;

    @Schema(description = "Email user", example = "kasir@bengkel.com")
    private String email;

    @Schema(description = "Nama lengkap user", example = "Budi Santoso")
    private String nama;

    @Schema(description = "Nomor telepon", example = "081234567890")
    private String noTelepon;

    @Schema(description = "Alamat", example = "Jl. Merdeka No. 1")
    private String alamat;

    @Schema(description = "Status user (0=nonaktif, 1=aktif)", example = "1")
    private String status;

    @Schema(description = "ID role", example = "2")
    private Long roleId;

    @Schema(description = "Nama role", example = "kasir")
    private String roleNama;

    @Schema(description = "ID perusahaan", example = "1")
    private Long perusahaanId;

    @Schema(description = "ID cabang", example = "3")
    private Long cabangId;

    @Schema(description = "Nama cabang", example = "Cabang Selatan")
    private String namaCabang;

    @Schema(description = "Google ID (jika login via Google)")
    private String googleId;

    @Schema(description = "URL foto profil")
    private String profilePicture;

    @Schema(description = "Status verifikasi email")
    private Boolean emailVerified;

    @Schema(description = "Tanggal user dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "Tanggal user terakhir diupdate")
    private LocalDateTime updatedAt;

    // ── Khusus role Mekanik (null untuk role lain) ──
    @Schema(description = "Kode mekanik (hanya role Mekanik)", example = "MK0001")
    private String kodeMekanik;

    @Schema(description = "Spesialisasi mekanik (hanya role Mekanik)")
    private String spesialisasi;

    @Schema(description = "Pengalaman mekanik (hanya role Mekanik)")
    private String pengalaman;

    @Schema(description = "Cabang penempatan mekanik (hanya role Mekanik)")
    private java.util.List<Long> cabangIds;
}
