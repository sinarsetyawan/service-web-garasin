package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.MutasiKas;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.AkunKasRepository;
import com.bengkel.mitra_bengkel.repository.MutasiKasRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Satu-satunya penulis mutasi_kas dan pengubah akun_kas.saldo_berjalan.
 * Ledger append-only (mirror StokService). Konkurensi dijaga dengan pessimistic
 * lock pada baris akun_kas sebelum saldo dihitung (docs §11.1).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MutasiKasService {

    private static final Logger log = LoggerFactory.getLogger(MutasiKasService.class);

    private final MutasiKasRepository mutasiKasRepository;
    private final AkunKasRepository akunKasRepository;

    /**
     * Mencatat satu mutasi kas & mengubah saldo akun. Menghitung saldo dari baris
     * akun_kas yang sudah dikunci (FOR UPDATE) agar aman terhadap transaksi bersamaan.
     */
    public MutasiKas catat(
            Long akunKasId,
            String arah,
            BigDecimal nominal,
            Long kategoriKasId,
            String referensiTipe,
            Long referensiId,
            Long pembayaranDetailId,
            String keterangan,
            Long perusahaanId,
            Long cabangId,
            Long createdBy) {

        if (nominal == null || nominal.signum() <= 0) {
            throw new BusinessException("Nominal mutasi harus lebih dari 0");
        }
        if (!KasConstant.Arah.VALID.contains(arah)) {
            throw new BusinessException("Arah mutasi tidak valid: " + arah);
        }

        // Kunci baris akun agar saldo tidak dibaca ganda oleh transaksi lain.
        AkunKas akun = akunKasRepository.findForUpdate(akunKasId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Akun kas tidak ditemukan"));

        BigDecimal saldoSebelum = akun.getSaldoBerjalan() != null ? akun.getSaldoBerjalan() : BigDecimal.ZERO;
        BigDecimal saldoSesudah = KasConstant.Arah.MASUK.equals(arah)
                ? saldoSebelum.add(nominal)
                : saldoSebelum.subtract(nominal);

        MutasiKas mutasi = MutasiKas.builder()
                .akunKasId(akunKasId)
                .tanggal(LocalDateTime.now())
                .arah(arah)
                .nominal(nominal)
                .saldoSebelum(saldoSebelum)
                .saldoSesudah(saldoSesudah)
                .kategoriKasId(kategoriKasId)
                .pembayaranDetailId(pembayaranDetailId)
                .referensiTipe(referensiTipe)
                .referensiId(referensiId)
                .keterangan(keterangan)
                .status(KasConstant.StatusMutasi.ACTIVE)
                .createdBy(createdBy)
                .build();

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        mutasi.setPerusahaan(perusahaan);

        if (cabangId != null) {
            Cabang cabang = new Cabang();
            cabang.setId(cabangId);
            mutasi.setCabang(cabang);
        }

        MutasiKas saved = mutasiKasRepository.save(mutasi);

        akun.setSaldoBerjalan(saldoSesudah);
        akunKasRepository.save(akun);

        log.info("Mutasi kas dicatat: akun={}, arah={}, nominal={}, saldo {} -> {}",
                akunKasId, arah, nominal, saldoSebelum, saldoSesudah);
        return saved;
    }

    /**
     * Membuat baris reversal (arah dibalik) untuk sebuah mutasi aktif, menandai
     * mutasi asal REVERSED, dan mengembalikan saldo. Ledger asli tetap ada.
     */
    public MutasiKas reversal(MutasiKas asal, Long createdBy) {
        if (KasConstant.StatusMutasi.REVERSED.equals(asal.getStatus())) {
            return asal; // sudah di-reverse
        }

        String arahBalik = KasConstant.Arah.MASUK.equals(asal.getArah())
                ? KasConstant.Arah.KELUAR
                : KasConstant.Arah.MASUK;

        Long perusahaanId = asal.getPerusahaan() != null ? asal.getPerusahaan().getId() : null;
        Long cabangId = asal.getCabang() != null ? asal.getCabang().getId() : null;

        MutasiKas reversal = catat(
                asal.getAkunKasId(),
                arahBalik,
                asal.getNominal(),
                asal.getKategoriKasId(),
                asal.getReferensiTipe(),
                asal.getReferensiId(),
                asal.getPembayaranDetailId(),
                "Pembatalan: " + (asal.getKeterangan() != null ? asal.getKeterangan() : asal.getReferensiTipe()),
                perusahaanId,
                cabangId,
                createdBy);
        reversal.setReversalOfId(asal.getId());
        mutasiKasRepository.save(reversal);

        asal.setStatus(KasConstant.StatusMutasi.REVERSED);
        mutasiKasRepository.save(asal);

        log.info("Mutasi kas {} di-reverse oleh mutasi {}", asal.getId(), reversal.getId());
        return reversal;
    }
}
