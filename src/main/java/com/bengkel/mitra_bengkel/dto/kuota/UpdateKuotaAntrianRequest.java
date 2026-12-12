package com.bengkel.mitra_bengkel.dto.kuota;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateKuotaAntrianRequest {

    @NotNull(message = "id wajib diisi")
    private Long id;

    @NotNull(message = "kuotaOnline wajib diisi")
    @Min(value = 0, message = "kuotaOnline tidak boleh negatif")
    private Integer kuotaOnline;

    @NotNull(message = "kuotaWalkin wajib diisi")
    @Min(value = 0, message = "kuotaWalkin tidak boleh negatif")
    private Integer kuotaWalkin;

    private Boolean forceWalkin;
}
