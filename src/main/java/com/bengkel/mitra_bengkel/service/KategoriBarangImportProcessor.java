package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.kategori_barang.CreateKategoriBarangRequest;
import com.bengkel.mitra_bengkel.dto.kategori_barang.ImportKategoriBarangItem;
import com.bengkel.mitra_bengkel.dto.kategori_barang.KategoriBarangResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menyimpan satu baris impor kategori barang dalam transaksi terpisah
 * (REQUIRES_NEW), sehingga kegagalan satu baris tidak me-rollback baris lain
 * dalam batch yang sama.
 *
 * <p>
 * Bean tersendiri (bukan method di {@link KategoriBarangService}) dengan alasan
 * yang sama seperti {@code SupplierImportProcessor}: {@code KategoriBarangService}
 * memasang {@code @Transactional} di level class, dan panggilan self-invocation
 * dari dalam class yang sama melewati proxy Spring sehingga {@code REQUIRES_NEW}
 * diabaikan.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KategoriBarangImportProcessor {

    private final KategoriBarangService kategoriBarangService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public KategoriBarangResponse saveOne(ImportKategoriBarangItem item, Long perusahaanId) {
        if (item.getNama() == null || item.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama kategori tidak boleh kosong");
        }

        CreateKategoriBarangRequest request = CreateKategoriBarangRequest.builder()
                .nama(item.getNama().trim())
                .status(blankToNull(item.getStatus()))
                .build();

        return kategoriBarangService.saveKategoriBarang(request, perusahaanId);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
