package com.bengkel.mitra_bengkel.dto.role;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleResponse {
    private Long id;
    private String name;
    private String description;
    private List<PermissionResponse> permissions;

    /**
     * true bila permission di atas berasal dari override khusus tenant aktif
     * (bukan default seed). Dipakai UI untuk menandai role yang sudah disesuaikan.
     */
    private boolean overridden;
}
