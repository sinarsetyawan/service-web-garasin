package com.bengkel.mitra_bengkel.service.payment;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.constant.MetodePembayaran;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailInput;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import org.springframework.stereotype.Component;

/** Tunai — dana masuk/keluar via akun tipe KAS. */
@Component
public class TunaiHandler implements PaymentMethodHandler {

    @Override
    public String kode() {
        return MetodePembayaran.TUNAI;
    }

    @Override
    public void validate(PembayaranDetailInput input, AkunKas akun) {
        if (!KasConstant.TipeAkun.KAS.equals(akun.getTipe())) {
            throw new BusinessException("Metode TUNAI harus menggunakan akun bertipe KAS");
        }
    }
}
