package com.bengkel.mitra_bengkel.constant;

import java.util.Set;

/**
 * Metode pembayaran angsuran (cicilan) pembelian hutang supplier.
 * Dipakai per baris pembelian_cicilan: TRANSFER, QRIS, atau TUNAI.
 */
public final class MetodePembayaran {
    public static final String TUNAI = "TUNAI";
    public static final String TRANSFER = "TRANSFER";
    public static final String QRIS = "QRIS";

    // Roadmap — metode pencatatan tambahan (belum masuk VALID; handler menyusul).
    public static final String KARTU_DEBIT = "KARTU_DEBIT";
    public static final String KARTU_KREDIT = "KARTU_KREDIT";
    public static final String VIRTUAL_ACCOUNT = "VIRTUAL_ACCOUNT";
    public static final String EWALLET = "EWALLET";

    /** Metode pembayaran yang valid & aktif saat ini. */
    public static final Set<String> VALID = Set.of(TUNAI, TRANSFER, QRIS);

    public static boolean isValid(String metode) {
        return metode != null && VALID.contains(metode.toUpperCase());
    }

    /**
     * Normalisasi metode bayar dari string bebas (lowercase UI: cash/transfer/qris,
     * atau uppercase konstanta) ke kode engine TUNAI/TRANSFER/QRIS. Default TUNAI.
     */
    public static String normalisasi(String metode) {
        if (metode == null) return TUNAI;
        switch (metode.trim().toLowerCase()) {
            case "transfer":
                return TRANSFER;
            case "qris":
                return QRIS;
            case "cash":
            case "tunai":
            default:
                return TUNAI;
        }
    }

    private MetodePembayaran() {
    }
}
