package com.bengkel.mitra_bengkel.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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
@Schema(description = "DTO untuk request tambah booking service baru")
public class CreateBookingServiceRequest {

    @NotNull(message = "Pelanggan ID tidak boleh kosong")
    @Schema(description = "ID Pelanggan", example = "1")
    private Long pelangganId;

    @Schema(description = "Tanggal Booking")
    private LocalDateTime tanggalBooking;

    @Schema(description = "Status Booking (BOOKED/CHECKIN/CANCEL/NO_SHOW/DONE) — opsional, default BOOKED", example = "BOOKED")
    private String statusBooking;

    @NotBlank(message = "channelBooking wajib diisi (ONLINE/WALK_IN/FRONTDESK)")
    @Schema(description = "Channel Booking", example = "ONLINE", allowableValues = { "ONLINE", "WALK_IN", "FRONTDESK" })
    private String channelBooking;

    @Schema(description = "Waktu Mulai Service (HH:mm)", example = "08:30")
    private LocalTime waktuMulai;

    @Schema(description = "Waktu Selesai Service (HH:mm)", example = "10:00")
    private LocalTime waktuSelesai;

    @Schema(description = "Override kuota walk-in — true jika user telah konfirmasi melebihi kuota soft", example = "false")
    private Boolean overrideWalkIn;

    @Schema(description = "Keluhan pelanggan")
    private String keluhan;

    @Schema(description = "Daftar ID layanan master yang dipilih")
    private List<Long> layananIds;
}
