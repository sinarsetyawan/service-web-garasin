package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.BarangRepository;
import com.bengkel.mitra_bengkel.repository.BarangStokRepository;
import com.bengkel.mitra_bengkel.repository.StokLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class StokService {

    private static final Logger log = LoggerFactory.getLogger(StokService.class);

    private final StokLogRepository stokLogRepository;
    private final BarangRepository barangRepository;
    private final BarangStokRepository barangStokRepository;
    private final BarangStokService barangStokService;

    /**
     * Mencatat history perubahan stok ke dalam tabel stok_log.
     * Jika jumlah > 0 -> tipe IN, jika jumlah < 0 -> tipe OUT.
     * Stok baru dapat di-override melalui parameter stokBaru (seperti fitur
     * Adjustment).
     */
    public void recordStokLog(
            Long barangId,
            Integer jumlah,
            Integer stokBaru,
            String referensiTipe,
            Long referensiId,
            Long perusahaanId,
            Long cabangId,
            Long createdBy) {
        log.info("Mencatat StokLog untuk barang_id: {}, jumlah: {}, tipe: {}, referensi_id: {}",
                barangId, jumlah, referensiTipe, referensiId);

        Barang barang = barangRepository.findByIdAndPerusahaanId(barangId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang dengan ID " + barangId + " tidak ditemukan"));

        // Fase 2: stok disimpan per cabang di barang_stok (dibuat bila belum ada).
        BarangStok barangStok = barangStokService.getOrCreate(barang, cabangId, perusahaanId);

        int stokSebelum = barangStok.getStok() != null ? barangStok.getStok() : 0;

        // Khusus untuk STOK_AWAL, stok_sebelum selalu 0 karena ini adalah input pertama
        if ("STOK_AWAL".equals(referensiTipe)) {
            stokSebelum = 0;
        }
        int perubahan;

        if (stokBaru != null) {
            perubahan = stokBaru - stokSebelum;
        } else {
            perubahan = jumlah != null ? jumlah : 0;
        }

        if (perubahan == 0) {
            log.info("Tidak ada perubahan stok untuk barang_id: {}", barangId);
            return;
        }

        String tipe = perubahan > 0 ? "IN" : "OUT";
        int stokSesudah = stokSebelum + perubahan;

        // Buat dan simpan riwayat StokLog
        StokLog stokLog = new StokLog();
        stokLog.setTipe(tipe);
        stokLog.setReferensiTipe(referensiTipe);
        stokLog.setReferensiId(referensiId);
        stokLog.setJumlah(Math.abs(perubahan));
        stokLog.setStokSebelum(stokSebelum);
        stokLog.setStokSesudah(stokSesudah);
        stokLog.setCreatedBy(createdBy);

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        stokLog.setPerusahaan(perusahaan);

        Cabang cabang = new Cabang();
        cabang.setId(cabangId);
        stokLog.setCabang(cabang);

        stokLog.setBarang(barang);

        stokLogRepository.save(stokLog);

        // Update stok pada baris barang_stok (per cabang)
        barangStok.setStok(stokSesudah);
        barangStokRepository.save(barangStok);

        log.info("Berhasil mencatat StokLog dan mengupdate stok barang_id: {} dari {} menjadi {}",
                barangId, stokSebelum, stokSesudah);
    }
}
