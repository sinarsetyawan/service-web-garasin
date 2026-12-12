package com.bengkel.mitra_bengkel.entity;

import com.bengkel.mitra_bengkel.constant.AntrianStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "antrian")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Antrian {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id", nullable = false)
    private Pelanggan pelanggan;

    @Column(name = "nomor_antrian", length = 20, nullable = false, unique = true)
    private String nomorAntrian;

    @Column(name = "status_antrian", length = 20)
    @Builder.Default
    private String statusAntrian = AntrianStatus.WAITING;

    @Column(name = "tanggal_antrian")
    @Builder.Default
    private LocalDateTime tanggalAntrian = LocalDateTime.now();

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perusahaan_id")
    private Perusahaan perusahaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cabang_id")
    private Cabang cabang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loket_id")
    private Loket loket;

    @Column(name = "booking_service_id")
    private Long bookingServiceId;

    @Column(name = "checkin_at")
    private LocalDateTime checkinAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
        if (updatedAt == null)
            updatedAt = now;
        if (tanggalAntrian == null)
            tanggalAntrian = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
