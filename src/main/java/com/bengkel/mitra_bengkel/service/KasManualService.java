package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.dto.pembayaran.PembayaranDetailInput;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.entity.KategoriKas;
import com.bengkel.mitra_bengkel.entity.Pembayaran;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.AkunKasRepository;
import com.bengkel.mitra_bengkel.repository.KategoriKasRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Kas masuk/keluar manual (operasional non-transaksi bengkel). Berjalan lewat
 * engine yang sama: satu pembayaran (referensi_tipe KAS_MASUK|KAS_KELUAR,
 * referensi_id null) + satu detail + satu mutasi (docs §8.1).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class KasManualService {

    private static final Logger log = LoggerFactory.getLogger(KasManualService.class);

    private final PembayaranService pembayaranService;
    private final KategoriKasRepository kategoriKasRepository;
    private final AkunKasRepository akunKasRepository;

    public Pembayaran catatKasMasuk(Long akunKasId, Long kategoriKasId, BigDecimal nominal, String metode,
            String keterangan, String referensiEksternal, Long perusahaanId, Long cabangId) {
        return catat(KasConstant.ReferensiTipe.KAS_MASUK, KasConstant.Arah.MASUK,
                akunKasId, kategoriKasId, nominal, metode, keterangan, referensiEksternal, perusahaanId, cabangId);
    }

    public Pembayaran catatKasKeluar(Long akunKasId, Long kategoriKasId, BigDecimal nominal, String metode,
            String keterangan, String referensiEksternal, Long perusahaanId, Long cabangId) {
        return catat(KasConstant.ReferensiTipe.KAS_KELUAR, KasConstant.Arah.KELUAR,
                akunKasId, kategoriKasId, nominal, metode, keterangan, referensiEksternal, perusahaanId, cabangId);
    }

    private Pembayaran catat(String referensiTipe, String arah, Long akunKasId, Long kategoriKasId,
            BigDecimal nominal, String metode, String keterangan, String referensiEksternal,
            Long perusahaanId, Long cabangId) {

        KategoriKas kategori = kategoriKasRepository.findByIdAndPerusahaanId(kategoriKasId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori kas tidak ditemukan"));
        if (!KasConstant.Sumber.MANUAL.equals(kategori.getSumber())) {
            throw new BusinessException("Kategori kas manual wajib bersumber MANUAL");
        }
        if (!arah.equals(kategori.getArah())) {
            throw new BusinessException("Arah kategori (" + kategori.getArah() + ") tidak sesuai dengan " + arah);
        }

        if (KasConstant.Arah.KELUAR.equals(arah)) {
            AkunKas akun = akunKasRepository.findByIdAndPerusahaanId(akunKasId, perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException("Akun kas tidak ditemukan"));
            BigDecimal saldo = akun.getSaldoBerjalan() != null ? akun.getSaldoBerjalan() : BigDecimal.ZERO;
            if (saldo.compareTo(nominal) < 0) {
                throw new BusinessException("Saldo akun tidak mencukupi untuk pengeluaran ini");
            }
        }

        PembayaranDetailInput detail = PembayaranDetailInput.builder()
                .metode(metode)
                .akunKasId(akunKasId)
                .nominal(nominal)
                .referensiEksternal(referensiEksternal)
                .build();

        log.info("Catat kas manual {} — kategori {}, nominal {}", referensiTipe, kategori.getNama(), nominal);
        return pembayaranService.post(referensiTipe, null, arah, nominal, List.of(detail),
                kategoriKasId, keterangan, perusahaanId, cabangId);
    }
}
