package com.bengkel.mitra_bengkel.constant;

import java.util.List;

/** Aspek layanan yang dinilai pelanggan. Satu submit mengisi seluruh kategori. */
public final class FeedbackKategori {
    public static final String PELAYANAN_KASIR = "PELAYANAN_KASIR";
    public static final String KECEPATAN_SERVIS = "KECEPATAN_SERVIS";
    public static final String KERAMAHAN_MEKANIK = "KERAMAHAN_MEKANIK";
    public static final String KEBERSIHAN_BENGKEL = "KEBERSIHAN_BENGKEL";

    /** Urutan kanonik keempat aspek. */
    public static final List<String> ALL = List.of(
            PELAYANAN_KASIR, KECEPATAN_SERVIS, KERAMAHAN_MEKANIK, KEBERSIHAN_BENGKEL);

    private FeedbackKategori() {
    }
}
