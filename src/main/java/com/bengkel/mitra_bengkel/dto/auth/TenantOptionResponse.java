package com.bengkel.mitra_bengkel.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Satu pilihan perusahaan (membership aktif) saat user perlu memilih tenant.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantOptionResponse {
    private Long perusahaanId;
    private String namaPerusahaan;
    private String role;
    private String statusPlatform;
}
