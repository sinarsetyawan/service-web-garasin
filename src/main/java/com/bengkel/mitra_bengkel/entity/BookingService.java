package com.bengkel.mitra_bengkel.entity;

import com.bengkel.mitra_bengkel.constant.BookingStatus;
import com.bengkel.mitra_bengkel.constant.ChannelBooking;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "booking_service")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "antrian_id")
    private Antrian antrian;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pelanggan_id")
    private Pelanggan pelanggan;

    @Column(name = "tanggal_booking")
    @Builder.Default
    private LocalDateTime tanggalBooking = LocalDateTime.now();

    @Column(name = "status_booking", length = 20)
    @Builder.Default
    private String statusBooking = BookingStatus.BOOKED;

    @Column(name = "waktu_mulai")
    private LocalTime waktuMulai;

    @Column(name = "waktu_selesai")
    private LocalTime waktuSelesai;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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

    @Column(name = "jenis_booking", length = 20)
    @Builder.Default
    private String channelBooking = ChannelBooking.ONLINE;

    @Column(name = "keluhan", columnDefinition = "text")
    private String keluhan;

    @Column(name = "kode_booking", length = 20)
    private String kodeBooking;

    @OneToMany(mappedBy = "bookingService", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BookingServiceLayanan> layananItems = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)
            createdAt = now;
        if (tanggalBooking == null)
            tanggalBooking = now;
        if (statusBooking == null)
            statusBooking = BookingStatus.BOOKED;
        if (channelBooking == null)
            channelBooking = ChannelBooking.ONLINE;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
