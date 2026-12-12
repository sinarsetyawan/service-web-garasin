package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "operasional")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Operasional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hari", nullable = false)
    private Integer hari; // 1=Senin..7=Minggu (ISO DayOfWeek)

    @Column(name = "nama_hari", length = 20)
    private String namaHari;

    @Column(name = "is_libur")
    @Builder.Default
    private Boolean isLibur = false;

    @Column(name = "jam_buka")
    private LocalTime jamBuka;

    @Column(name = "jam_tutup")
    private LocalTime jamTutup;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;
}
