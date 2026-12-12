package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.supplier.CreateSupplierRequest;
import com.bengkel.mitra_bengkel.dto.supplier.ImportSupplierItem;
import com.bengkel.mitra_bengkel.dto.supplier.SupplierResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menyimpan satu baris impor supplier dalam transaksi terpisah (REQUIRES_NEW),
 * sehingga kegagalan satu baris tidak me-rollback baris lain dalam batch yang sama.
 *
 * <p>
 * <b>Kenapa ini bean tersendiri, bukan method di {@link SupplierService}?</b>
 * {@code SupplierService} memasang {@code @Transactional} di level class, dan
 * dukungan transaksi Spring berbasis proxy. Kalau loop impor memanggil
 * {@code this.saveSupplier(...)} dari dalam {@code SupplierService}, panggilan itu
 * tidak melewati proxy sehingga {@code REQUIRES_NEW} diabaikan dan semua baris
 * berbagi satu transaksi. Baris yang gagal menandai transaksi bersama itu
 * {@code rollbackOnly}, jadi commit akhirnya melempar
 * {@code UnexpectedRollbackException} — laporan mengklaim N baris berhasil padahal
 * nol baris tersimpan. Dengan bean terpisah, pemanggilan melewati proxy dan tiap
 * baris benar-benar punya transaksinya sendiri.
 *
 * <p>
 * <b>Jangan diparalelkan.</b> {@code assignKodeSupplier} di {@code SupplierService}
 * menghitung {@code kodeSupplier} dengan MAX+1 per cabang tanpa lock — nomor urut
 * baris berikutnya baru benar bila baris sebelumnya sudah commit. Memproses secara
 * paralel akan membuat beberapa baris memperebutkan nomor urut yang sama; index unik
 * di database menangkapnya sebagai kegagalan per baris (bukan silent corruption),
 * tapi tetap harus dihindari karena hasilnya jadi tidak deterministik.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierImportProcessor {

    private final SupplierService supplierService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SupplierResponse saveOne(ImportSupplierItem item, Long perusahaanId, Long cabangId) {
        if (item.getNamaSupplier() == null || item.getNamaSupplier().isBlank()) {
            throw new IllegalArgumentException("Nama supplier tidak boleh kosong");
        }
        if (item.getAlamat() == null || item.getAlamat().isBlank()) {
            throw new IllegalArgumentException("Alamat tidak boleh kosong");
        }

        CreateSupplierRequest request = CreateSupplierRequest.builder()
                .namaSupplier(item.getNamaSupplier().trim())
                .noHp(blankToNull(item.getNoHp()))
                .email(blankToNull(item.getEmail()))
                .alamat(item.getAlamat().trim())
                .namaKontak(blankToNull(item.getNamaKontak()))
                .build();

        return supplierService.saveSupplier(request, perusahaanId, cabangId);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
