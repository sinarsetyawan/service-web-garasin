package com.bengkel.mitra_bengkel.dto.auth;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SelectTenantRequest {
    @NotNull(message = "perusahaanId wajib diisi")
    private Long perusahaanId;
}
