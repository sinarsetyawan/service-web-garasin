package com.bengkel.mitra_bengkel.dto.barang;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpsertBarangStokCabangRequest {

    @NotNull(message = "Cabang tidak boleh kosong")
    private Long cabangId;

    private Integer stok;
    private Integer stokMinimum;
    private String lokasiRak;
    private String namaOverride;
    private BigDecimal hargaJualOverride;
    private BigDecimal hargaBeliOverride;
    private String status;
}
