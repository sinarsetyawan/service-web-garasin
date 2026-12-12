package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "transaksi_layanan_mekanik")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaksiLayananMekanik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_layanan_id", nullable = false)
    private TransaksiLayanan transaksiLayanan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mekanik_id", nullable = false)
    private Mekanik mekanik;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
