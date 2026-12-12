package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.DaftarKendaraanResponse;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.CreateDaftarKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.ImportDaftarKendaraanItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menyimpan satu baris impor daftar kendaraan dalam transaksi terpisah
 * (REQUIRES_NEW), sehingga kegagalan satu baris tidak me-rollback baris lain
 * dalam batch yang sama.
 *
 * <p>
 * Bean tersendiri (bukan method di {@link DaftarKendaraanService}) dengan alasan
 * yang sama seperti {@code SupplierImportProcessor}: panggilan self-invocation
 * dari dalam class yang sama melewati proxy Spring sehingga {@code REQUIRES_NEW}
 * diabaikan bila dipanggil langsung dari {@code DaftarKendaraanService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DaftarKendaraanImportProcessor {

    private final DaftarKendaraanService daftarKendaraanService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public DaftarKendaraanResponse saveOne(ImportDaftarKendaraanItem item, Long perusahaanId) {
        if (item.getMerk() == null || item.getMerk().isBlank()) {
            throw new IllegalArgumentException("Merk kendaraan tidak boleh kosong");
        }
        if (item.getTipe() == null || item.getTipe().isBlank()) {
            throw new IllegalArgumentException("Tipe kendaraan tidak boleh kosong");
        }

        CreateDaftarKendaraanRequest request = CreateDaftarKendaraanRequest.builder()
                .merk(item.getMerk().trim())
                .tipe(item.getTipe().trim())
                .build();

        return daftarKendaraanService.saveDaftarKendaraan(request, perusahaanId);
    }
}
