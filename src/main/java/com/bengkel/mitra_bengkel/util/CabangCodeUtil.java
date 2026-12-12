package com.bengkel.mitra_bengkel.util;

public final class CabangCodeUtil {

    private CabangCodeUtil() {
    }

    /**
     * Generate kode cabang dengan menggabungkan ID perusahaan dan nomor urut.
     * ID perusahaan minimal 3 digit (di-pad untuk ID kecil), namun otomatis
     * melebar jika ID sudah lebih dari 3 digit sehingga tidak terpatok 3 digit.
     * Nomor urut tetap minimal 2 digit.
     * Contoh: (10, 1) -> "01001", (1234, 1) -> "123401".
     */
    public static String generateKodeCabang(Long perusahaanId, int nomorUrut) {
        String idPart = (perusahaanId > 999)
                ? String.valueOf(perusahaanId)
                : String.format("%03d", perusahaanId);
        return idPart + String.format("%02d", nomorUrut);
    }
}
