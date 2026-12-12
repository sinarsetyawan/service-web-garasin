package com.bengkel.mitra_bengkel.constant;

import java.util.Map;
import java.util.Set;

/**
 * Konstanta terpusat untuk modul Kas & Bank / Payment Engine.
 * Semua nilai enum disimpan sebagai String (mengikuti konvensi status codebase),
 * bukan enum DB. Lihat docs/payment_engine.md.
 */
public final class KasConstant {

    private KasConstant() {
    }

    /** Tipe akun kas. */
    public static final class TipeAkun {
        public static final String KAS = "KAS";
        public static final String BANK = "BANK";
        public static final Set<String> VALID = Set.of(KAS, BANK);

        private TipeAkun() {
        }
    }

    /** Arah arus uang. */
    public static final class Arah {
        public static final String MASUK = "MASUK";
        public static final String KELUAR = "KELUAR";
        public static final Set<String> VALID = Set.of(MASUK, KELUAR);

        private Arah() {
        }
    }

    /** Sumber kategori kas. */
    public static final class Sumber {
        public static final String OTOMATIS = "OTOMATIS";
        public static final String MANUAL = "MANUAL";
        public static final Set<String> VALID = Set.of(OTOMATIS, MANUAL);

        private Sumber() {
        }
    }

    /** Referensi tipe dokumen sumber pembayaran. */
    public static final class ReferensiTipe {
        public static final String SERVICE = "SERVICE";
        public static final String PENJUALAN = "PENJUALAN";
        public static final String PEMBELIAN = "PEMBELIAN";
        public static final String CICILAN_HUTANG = "CICILAN_HUTANG";
        public static final String REFUND = "REFUND";
        public static final String RETUR_JUAL = "RETUR_JUAL";
        public static final String RETUR_BELI = "RETUR_BELI";
        public static final String KAS_MASUK = "KAS_MASUK";
        public static final String KAS_KELUAR = "KAS_KELUAR";

        private ReferensiTipe() {
        }
    }

    /** Status header pembayaran. */
    public static final class StatusPembayaran {
        public static final String DRAFT = "DRAFT";
        public static final String POSTED = "POSTED";
        public static final String VOID = "VOID";

        private StatusPembayaran() {
        }
    }

    /** Status baris mutasi kas. */
    public static final class StatusMutasi {
        public static final String ACTIVE = "ACTIVE";
        public static final String REVERSED = "REVERSED";

        private StatusMutasi() {
        }
    }

    /**
     * Pemetaan referensi_tipe → kode kategori_kas sistem untuk sumber OTOMATIS.
     * Kas manual (KAS_MASUK/KAS_KELUAR) tidak dipetakan di sini — kategori dipilih user.
     */
    public static final Map<String, String> KATEGORI_OTOMATIS = Map.of(
            ReferensiTipe.SERVICE, "SERVIS",
            ReferensiTipe.PENJUALAN, "PENJUALAN",
            ReferensiTipe.PEMBELIAN, "PEMBELIAN",
            ReferensiTipe.CICILAN_HUTANG, "PEMBAYARAN_HUTANG",
            ReferensiTipe.REFUND, "REFUND",
            ReferensiTipe.RETUR_JUAL, "RETUR_PENJUALAN",
            ReferensiTipe.RETUR_BELI, "RETUR_PEMBELIAN");
}
