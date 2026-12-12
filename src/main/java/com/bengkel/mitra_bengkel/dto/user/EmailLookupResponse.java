package com.bengkel.mitra_bengkel.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO hasil pengecekan email user")
public class EmailLookupResponse {

    @Schema(description = "True bila email sudah terdaftar sebagai user", example = "true")
    private boolean exists;

    @Schema(description = "Nama user bila email terdaftar", example = "Budi Santoso")
    private String nama;

    @Schema(description = "True bila user sudah menjadi anggota perusahaan aktif", example = "false")
    private boolean alreadyMember;
}
