package com.bengkel.mitra_bengkel.dto.feedback;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Ringkasan laporan feedback: total, rata-rata bintang, dan distribusi jumlah per bintang")
public class FeedbackReportSummary {
    /** Jumlah transaksi (feedback ter-agregat) yang cocok dengan filter. */
    private long totalFeedback;
    /** Rata-rata bintang seluruh transaksi terfilter (0 bila kosong), 1 desimal. */
    private double avgRating;
    /** Distribusi jumlah transaksi per bintang, kunci 1..5 selalu ada. */
    private Map<Integer, Long> distribusi;
}
