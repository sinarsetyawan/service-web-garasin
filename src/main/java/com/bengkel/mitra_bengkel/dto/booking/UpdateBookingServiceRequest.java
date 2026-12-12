package com.bengkel.mitra_bengkel.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update data booking service")
public class UpdateBookingServiceRequest {

    @NotNull(message = "ID booking tidak boleh kosong")
    @Schema(description = "ID Booking", example = "1")
    private Long id;

    @Schema(description = "ID Antrian (opsional, hanya bila booking sudah check-in)", example = "101")
    private Long antrianId;

    @Schema(description = "Tanggal Booking")
    private LocalDateTime tanggalBooking;

    @Schema(description = "Status Booking (BOOKED/CHECKIN/CANCEL/NO_SHOW/DONE)", example = "BOOKED")
    private String statusBooking;

    @Schema(description = "Channel Booking", example = "ONLINE", allowableValues = { "ONLINE", "WALK_IN", "FRONTDESK" })
    private String channelBooking;

    @Schema(description = "Waktu Mulai Service (HH:mm)", example = "08:30")
    private LocalTime waktuMulai;

    @Schema(description = "Waktu Selesai Service (HH:mm)", example = "10:00")
    private LocalTime waktuSelesai;

    @Schema(description = "Keluhan pelanggan")
    private String keluhan;

    @Schema(description = "Daftar ID layanan master — kosongkan semua bila array kosong, null = tidak ubah")
    private List<Long> layananIds;
}
