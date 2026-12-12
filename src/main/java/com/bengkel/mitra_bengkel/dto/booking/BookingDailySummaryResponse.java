package com.bengkel.mitra_bengkel.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingDailySummaryResponse {
    private String tanggal; // "YYYY-MM-DD"
    @Builder.Default private Long online = 0L;
    @Builder.Default private Long walkIn = 0L;
    @Builder.Default private Long frontdesk = 0L;
    @Builder.Default private Long total = 0L;
}
