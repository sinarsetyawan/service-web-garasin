package com.bengkel.mitra_bengkel.dto.feedback;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReplyFeedbackRequest {
    @NotBlank(message = "Balasan wajib diisi")
    private String balasan;
}
