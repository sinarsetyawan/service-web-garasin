package com.bengkel.mitra_bengkel.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {
    private String nama;
    private String noTelepon;
    private String alamat;
    private String password;
    private String newPassword;
    private Long roleId;
    private String namaPerusahaan;
    private String namaCabang;
    private String alamatPerusahaan;
    private String alamatCabang;
}
