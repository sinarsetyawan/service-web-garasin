package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "booking_service_layanan")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingServiceLayanan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_service_id", nullable = false)
    private BookingService bookingService;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "layanan_id", nullable = false)
    private Layanan layanan;

    @Column(name = "kode_layanan_snapshot", length = 50)
    private String kodeLayananSnapshot;

    @Column(name = "nama_layanan_snapshot", nullable = false)
    private String namaLayananSnapshot;

    @Column(name = "harga_layanan_snapshot", precision = 18, scale = 2, nullable = false)
    private BigDecimal hargaLayananSnapshot;

    @Column(name = "durasi_snapshot")
    private Integer durasiSnapshot;

    @Column(name = "perusahaan_id", nullable = false)
    private Long perusahaanId;

    @Column(name = "cabang_id", nullable = false)
    private Long cabangId;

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
