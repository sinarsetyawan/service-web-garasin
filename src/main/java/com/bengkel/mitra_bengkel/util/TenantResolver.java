package com.bengkel.mitra_bengkel.util;

import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Me-resolve "tenant yang sedang dipilih" untuk request saat ini.
 *
 * Karena seorang user bisa aktif di banyak perusahaan sekaligus (multi-aktif),
 * perusahaan yang dipakai sebuah request ditentukan oleh tenant terpilih di JWT
 * ({@link JwtContext#getCurrentPerusahaanId()}), bukan oleh baris user.
 */
@Component
@RequiredArgsConstructor
public class TenantResolver {

    private final PerusahaanRepository perusahaanRepository;

    /** ID perusahaan terpilih: cek ThreadLocal override (SuperAdmin) dulu, lalu JWT. */
    public Long currentPerusahaanId() {
        Long override = SuperAdminTenantOverride.getPerusahaanId();
        if (override != null) return override;
        return JwtContext.getCurrentPerusahaanId();
    }

    /** Cabang terpilih: cek ThreadLocal override (SuperAdmin) dulu, lalu JWT. */
    public Long currentCabangId() {
        Long override = SuperAdminTenantOverride.getCabangId();
        if (override != null) return override;
        return JwtContext.getCurrentCabangId();
    }

    /** Perusahaan terpilih; melempar error bila sesi belum memilih tenant atau tenant tidak valid. */
    public Perusahaan requireCurrentPerusahaan() {
        Long perusahaanId = currentPerusahaanId();
        if (perusahaanId == null) {
            throw new BusinessException("Sesi belum memilih perusahaan. Silakan pilih perusahaan terlebih dahulu.");
        }
        return perusahaanRepository.findById(perusahaanId)
                .orElseThrow(() -> new BusinessException("Perusahaan pada sesi tidak ditemukan"));
    }
}
