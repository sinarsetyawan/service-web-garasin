package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.layanan.CreateLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.ImportLayananItem;
import com.bengkel.mitra_bengkel.dto.layanan.LayananResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menyimpan satu baris impor layanan dalam transaksi terpisah (REQUIRES_NEW),
 * sehingga kegagalan satu baris tidak me-rollback baris lain dalam batch yang sama.
 *
 * <p>
 * <b>Kenapa ini bean tersendiri, bukan method di {@link LayananService}?</b>
 * {@code LayananService} memasang {@code @Transactional} di level class, dan
 * dukungan transaksi Spring berbasis proxy. Kalau loop impor memanggil
 * {@code this.saveLayanan(...)} dari dalam {@code LayananService}, panggilan itu
 * tidak melewati proxy sehingga {@code REQUIRES_NEW} diabaikan dan semua baris
 * berbagi satu transaksi. Baris yang gagal menandai transaksi bersama itu
 * {@code rollbackOnly}, jadi commit akhirnya melempar
 * {@code UnexpectedRollbackException} — laporan mengklaim N baris berhasil padahal
 * nol baris tersimpan. Dengan bean terpisah, pemanggilan melewati proxy dan tiap
 * baris benar-benar punya transaksinya sendiri.
 *
 * <p>
 * <b>Jangan diparalelkan.</b> {@code kodeLayanan} dibuat lewat
 * {@code NomorTransaksiService.generateKode}, read-modify-write tanpa lock terhadap
 * kolom {@code layanan.kode_layanan} yang unik — sama persis mekanisme
 * {@code kodeBarang}. Pemrosesan sekuensial adalah syarat kebenaran, bukan sekadar
 * gaya.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LayananImportProcessor {

    private final LayananService layananService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public LayananResponse saveOne(ImportLayananItem item, Long perusahaanId, Long cabangId) {
        if (item.getNamaLayanan() == null || item.getNamaLayanan().isBlank()) {
            throw new IllegalArgumentException("Nama layanan tidak boleh kosong");
        }
        if (item.getDurasi() == null) {
            throw new IllegalArgumentException("Durasi tidak boleh kosong");
        }
        if (item.getHargaLayanan() == null) {
            throw new IllegalArgumentException("Harga layanan tidak boleh kosong");
        }

        CreateLayananRequest request = CreateLayananRequest.builder()
                .namaLayanan(item.getNamaLayanan().trim())
                .durasi(item.getDurasi())
                .hargaLayanan(item.getHargaLayanan())
                .statusLayanan(item.getStatusLayanan())
                .namaOverride(blankToNull(item.getNamaOverride()))
                .hargaLayananOverride(item.getHargaLayananOverride())
                .durasiOverride(item.getDurasiOverride())
                .build();

        return layananService.saveLayanan(request, perusahaanId, cabangId);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
