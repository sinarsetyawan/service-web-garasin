package com.bengkel.mitra_bengkel.util;

public final class SupplierCodeUtil {

    private SupplierCodeUtil() {
    }

    /**
     * Generate kode supplier dengan menggabungkan nomor urut cabang dan sequence
     * supplier pada cabang tersebut. Nomor cabang selalu 2 digit, sequence minimal
     * 3 digit namun otomatis melebar bila sudah lebih dari 999.
     * Contoh: (1, 1) -> "01001", (2, 12) -> "02012", (1, 1000) -> "011000".
     *
     * <p>
     * Nomor cabang null (user tanpa cabang aktif, atau perusahaan yang belum punya
     * cabang) dianggap 0 sehingga menghasilkan prefix "00".
     */
    public static String generateKodeSupplier(Integer nomorUrutCabang, int sequence) {
        int nomorCabang = (nomorUrutCabang == null) ? 0 : nomorUrutCabang;
        return String.format("%02d", nomorCabang) + String.format("%03d", sequence);
    }
}
