package com.bengkel.mitra_bengkel.util;

/** Batas ukuran halaman agar perPage besar tidak membebani DB (DoS guard). */
public final class PaginationUtil {

    public static final int MAX_PER_PAGE = 100;

    private PaginationUtil() {
    }

    public static int clampLimit(int perPage) {
        if (perPage < 1) {
            return 1;
        }
        return Math.min(perPage, MAX_PER_PAGE);
    }
}
