package com.bengkel.mitra_bengkel.service.payment;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.constant.MetodePembayaran;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailInput;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import org.springframework.stereotype.Component;

/** Transfer — dana masuk/keluar via akun tipe BANK. */
@Component
public class TransferHandler implements PaymentMethodHandler {

    @Override
    public String kode() {
        return MetodePembayaran.TRANSFER;
    }

    @Override
    public void validate(PembayaranDetailInput input, AkunKas akun) {
        if (!KasConstant.TipeAkun.BANK.equals(akun.getTipe())) {
            throw new BusinessException("Metode TRANSFER harus menggunakan akun bertipe BANK");
        }
    }
}
