package com.bengkel.mitra_bengkel.dto.barang;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BarangStokCabangResponse {
    private Long cabangId;
    private String namaCabang;
    private String kodeCabang;
    private String namaOverride;
    private Integer stok;
    private Integer stokMinimum;
    private String lokasiRak;
    private BigDecimal hargaJualOverride;
    private BigDecimal hargaBeliOverride;
    private String status;
}
