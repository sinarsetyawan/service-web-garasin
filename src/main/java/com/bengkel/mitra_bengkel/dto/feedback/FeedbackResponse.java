package com.bengkel.mitra_bengkel.dto.feedback;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/** Feedback ter-agregat per transaksi (rating tiap aspek digabung). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Feedback pelanggan per transaksi beserta rating tiap aspek")
public class FeedbackResponse {

    private Long transaksiId;
    private String kodeTransaksi;
    private Integer pelangganId;
    private String pelangganNama;
    private Long cabangId;
    private String namaCabang;
    private String komentar;
    private String balasan;
    private String status;
    private Double avgRating;
    private LocalDateTime createdAt;

    private List<FeedbackRatingDto> ratings;
}
