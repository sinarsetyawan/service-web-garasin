package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Satu permission yang di-grant oleh override tenant tertentu. Set baris untuk
 * satu override = permission efektif role tsb pada tenant tsb (semantik replace).
 */
@Entity
@Table(name = "perusahaan_role_override_permission", uniqueConstraints = @UniqueConstraint(columnNames = {
        "override_id", "permission_id" }))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerusahaanRoleOverridePermission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "override_id", nullable = false)
    private PerusahaanRoleOverride override;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;
}
