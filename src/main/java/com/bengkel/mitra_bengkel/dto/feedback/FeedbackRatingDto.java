package com.bengkel.mitra_bengkel.dto.feedback;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Rating satu aspek layanan")
public class FeedbackRatingDto {
    private String kategori;
    private Short rating;
}
