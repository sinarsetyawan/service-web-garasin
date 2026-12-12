package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.barang.CreateBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.ImportBarangItem;
import com.bengkel.mitra_bengkel.entity.Barang;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Menyimpan satu baris impor barang dalam transaksi terpisah (REQUIRES_NEW),
 * sehingga kegagalan satu baris tidak me-rollback baris lain dalam batch yang sama.
 *
 * <p>
 * <b>Kenapa ini bean tersendiri, bukan method di {@link BarangService}?</b>
 * {@code BarangService} memasang {@code @Transactional} di level class, dan dukungan
 * transaksi Spring berbasis proxy. Kalau loop impor memanggil {@code this.saveBarang(...)}
 * dari dalam {@code BarangService}, panggilan itu tidak melewati proxy sehingga
 * {@code REQUIRES_NEW} diabaikan dan semua baris berbagi satu transaksi. Lebih buruk
 * lagi, menangkap exception di loop tidak menolong: baris yang gagal sudah menandai
 * transaksi bersama itu {@code rollbackOnly}, jadi commit akhirnya melempar
 * {@code UnexpectedRollbackException} — laporan mengklaim N baris berhasil padahal
 * nol baris tersimpan. Dengan bean terpisah, pemanggilan melewati proxy dan tiap
 * baris benar-benar punya transaksinya sendiri.
 *
 * <p>
 * <b>Jangan diparalelkan.</b> {@code saveBarang} membaca {@code JwtContext} yang
 * berbasis ThreadLocal, dan {@code NomorTransaksiService.generateKode} melakukan
 * read-modify-write tanpa lock terhadap kolom {@code barang.kode_barang} yang unik.
 * Pemrosesan sekuensial adalah syarat kebenaran, bukan sekadar gaya.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BarangImportProcessor {

    private final BarangService barangService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Barang saveOne(ImportBarangItem item, Long perusahaanId, Long cabangId) {
        if (item.getNamaBarang() == null || item.getNamaBarang().isBlank()) {
            throw new IllegalArgumentException("Nama barang tidak boleh kosong");
        }
        if (item.getKategoriId() == null) {
            throw new IllegalArgumentException("Kategori tidak boleh kosong");
        }
        if (item.getSatuanId() == null) {
            throw new IllegalArgumentException("Satuan tidak boleh kosong");
        }

        boolean reminder = (item.getIsReminder() != null)
                ? item.getIsReminder()
                : (item.getIntervalKm() != null || item.getIntervalBulan() != null);

        CreateBarangRequest request = CreateBarangRequest.builder()
                .namaBarang(item.getNamaBarang().trim())
                .kategoriId(item.getKategoriId())
                .satuanId(item.getSatuanId())
                // Stok/stok minimum/lokasi rak opsional: kosong berarti 0 / tanpa lokasi.
                // Dipakai oleh impor per-cabang (mis. /barang); impor master (/master-barang)
                // tidak pernah mengirim field ini sehingga tetap default 0 seperti semula.
                .stok(item.getStok() != null ? item.getStok() : 0)
                .stokMinimum(item.getStokMinimum() != null ? item.getStokMinimum() : 0)
                .hargaBeli(item.getHargaBeli() != null ? item.getHargaBeli() : BigDecimal.ZERO)
                .hargaJual(item.getHargaJual() != null ? item.getHargaJual() : BigDecimal.ZERO)
                .supplierId(item.getSupplierId())
                .deskripsi(item.getDeskripsi())
                .lokasiRak(item.getLokasiRak())
                .status("AKTIF")
                .isReminder(reminder)
                .intervalKm(reminder ? item.getIntervalKm() : null)
                .intervalBulan(reminder ? item.getIntervalBulan() : null)
                .barcodes(item.getBarcodes())
                .build();

        return barangService.saveBarang(request, perusahaanId, cabangId);
    }
}
