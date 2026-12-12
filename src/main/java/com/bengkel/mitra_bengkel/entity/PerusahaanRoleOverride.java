package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Penanda bahwa sebuah tenant (perusahaan) meng-override permission untuk sebuah
 * role bawaan. Keberadaan baris ini = override aktif; detail permission-nya ada di
 * {@link PerusahaanRoleOverridePermission}. Lihat V33__role_override.sql.
 */
@Entity
@Table(name = "perusahaan_role_override", uniqueConstraints = @UniqueConstraint(columnNames = { "perusahaan_id",
        "role_id" }))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerusahaanRoleOverride {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id", nullable = false)
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;
}
