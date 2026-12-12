package com.bengkel.mitra_bengkel.constant;

/**
 * Status langganan platform untuk Perusahaan.
 *
 * Siklus hidup (jika belum/berhenti bayar):
 * TRIAL (14 hari) -> GRACE_PERIOD (7 hari) -> EXPIRED_LIMITED (1 bulan)
 * -> SUSPENDED (3 bulan) -> TERMINATED (6 bulan).
 * Begitu tagihan dibayar -> ACTIVE.
 */
public final class PlatformStatus {
    public static final String ACTIVE = "ACTIVE";
    public static final String TRIAL = "TRIAL";
    public static final String GRACE_PERIOD = "GRACE_PERIOD";
    public static final String EXPIRED_LIMITED = "EXPIRED_LIMITED";
    public static final String SUSPENDED = "SUSPENDED";
    public static final String TERMINATED = "TERMINATED";

    private PlatformStatus() {
    }

    /** Login penuh untuk semua role: ACTIVE, TRIAL, GRACE_PERIOD. */
    public static boolean isLoginAllowedForAll(String status) {
        return ACTIVE.equals(status) || TRIAL.equals(status) || GRACE_PERIOD.equals(status);
    }

    /** Hanya Owner yang boleh login (untuk melunasi tagihan): EXPIRED_LIMITED, SUSPENDED. */
    public static boolean isOwnerOnly(String status) {
        return EXPIRED_LIMITED.equals(status) || SUSPENDED.equals(status);
    }

    /** Diblokir untuk semua role termasuk Owner: TERMINATED. */
    public static boolean isBlocked(String status) {
        return TERMINATED.equals(status);
    }
}
