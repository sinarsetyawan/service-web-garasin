package com.bengkel.mitra_bengkel.service.payment;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.constant.MetodePembayaran;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailInput;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import org.springframework.stereotype.Component;

/** QRIS — dana masuk ke akun bank penerima yang dipilih user. */
@Component
public class QrisHandler implements PaymentMethodHandler {

    @Override
    public String kode() {
        return MetodePembayaran.QRIS;
    }

    @Override
    public void validate(PembayaranDetailInput input, AkunKas akun) {
        if (!KasConstant.TipeAkun.BANK.equals(akun.getTipe())) {
            throw new BusinessException("Metode QRIS harus menggunakan akun bank penerima (tipe BANK)");
        }
    }
}
