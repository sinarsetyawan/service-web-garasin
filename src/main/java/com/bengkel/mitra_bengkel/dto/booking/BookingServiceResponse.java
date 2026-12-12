package com.bengkel.mitra_bengkel.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "DTO untuk response data booking service")
public class BookingServiceResponse {

    @Schema(description = "ID Booking", example = "1")
    private Long id;

    @Schema(description = "ID Antrian", example = "101")
    private Long antrianId;

    @Schema(description = "Tanggal Booking")
    private LocalDateTime tanggalBooking;

    @Schema(description = "Status Booking", example = "BOOKED")
    private String statusBooking;

    @Schema(description = "Channel Booking", example = "ONLINE")
    private String channelBooking;

    @Schema(description = "Waktu Mulai Service (HH:mm)", example = "08:30")
    private LocalTime waktuMulai;

    @Schema(description = "Waktu Selesai Service (HH:mm)", example = "10:00")
    private LocalTime waktuSelesai;

    @Schema(description = "Tanggal data dibuat")
    private LocalDateTime createdAt;

    @Schema(description = "nomor antrian", example = "1")
    private String nomorAntrian;

    @Schema(description = "Tanggal data terakhir diupdate")
    private LocalDateTime updatedAt;

    @Schema(description = "Nama cabang")
    private String namaCabang;

    @Schema(description = "Kode cabang")
    private String kodeCabang;

    @Schema(description = "Alamat cabang")
    private String alamatCabang;

    @Schema(description = "Nomor telepon cabang")
    private String teleponCabang;

    @Schema(description = "Kode booking BKyyMMddNN")
    private String kodeBooking;

    @Schema(description = "Keluhan customer")
    private String keluhan;

    @Schema(description = "Nama pelanggan yang melakukan booking")
    private String namaPelanggan;

    @Schema(description = "Email pelanggan")
    private String emailPelanggan;

    @Schema(description = "Layanan yang dipilih customer")
    private List<BookingLayananItemResponse> layananItems;
}
