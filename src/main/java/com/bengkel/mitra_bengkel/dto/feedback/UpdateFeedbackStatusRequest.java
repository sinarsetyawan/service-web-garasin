package com.bengkel.mitra_bengkel.dto.feedback;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateFeedbackStatusRequest {
    @NotBlank(message = "Status wajib diisi")
    private String status;
}
