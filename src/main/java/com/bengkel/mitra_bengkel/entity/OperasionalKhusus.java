package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "operasional_khusus")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperasionalKhusus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id", nullable = false)
    private Cabang cabang;

    @Column(name = "tanggal", nullable = false)
    private LocalDate tanggal;

    @Column(name = "keterangan", length = 255)
    private String keterangan;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
