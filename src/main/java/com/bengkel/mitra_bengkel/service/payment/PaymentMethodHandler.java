package com.bengkel.mitra_bengkel.service.payment;

import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailInput;
import com.bengkel.mitra_bengkel.entity.AkunKas;

/**
 * Strategy per metode pembayaran. Menambah metode baru = mendaftarkan
 * implementasi @Component baru — modul transaksi tidak berubah (docs §16.1).
 */
public interface PaymentMethodHandler {

    /** Kode metode yang ditangani (dari constant/MetodePembayaran). */
    String kode();

    /**
     * Validasi baris pembayaran terhadap akun kas tujuan/sumber yang dipilih.
     * Lempar BusinessException bila tidak valid. Semua handler berujung sama:
     * membuat mutasi_kas lewat MutasiKasService (dilakukan oleh PembayaranService).
     */
    void validate(PembayaranDetailInput input, AkunKas akun);
}
