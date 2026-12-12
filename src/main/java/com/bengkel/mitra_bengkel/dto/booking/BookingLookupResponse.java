package com.bengkel.mitra_bengkel.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingLookupResponse {
    private Long id;
    private String kodeBooking;
    private String keluhan;
    private List<BookingLayananItemResponse> layananItems;
    private Long pelangganId;
    private String namaPelanggan;
    private String emailPelanggan;
    private String noHpPelanggan;
}
