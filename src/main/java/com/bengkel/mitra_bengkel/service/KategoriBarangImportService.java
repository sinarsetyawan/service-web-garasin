package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.kategori_barang.ImportKategoriBarangItem;
import com.bengkel.mitra_bengkel.dto.kategori_barang.ImportKategoriBarangResponse;
import com.bengkel.mitra_bengkel.dto.kategori_barang.ImportKategoriBarangRowResult;
import com.bengkel.mitra_bengkel.dto.kategori_barang.KategoriBarangResponse;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orkestrator impor massal kategori barang: memproses baris satu per satu lewat
 * {@link KategoriBarangImportProcessor} dan mengumpulkan laporan per baris.
 *
 * <p>
 * <b>Class ini sengaja TIDAK diberi {@code @Transactional}</b> (pola sama dengan
 * {@code SupplierImportService}) — supaya tiap {@code REQUIRES_NEW} di processor
 * benar-benar berdiri sendiri, bukan transaksi bersarang dari satu transaksi induk.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KategoriBarangImportService {

    private final KategoriBarangImportProcessor processor;

    public ImportKategoriBarangResponse importKategoriBarang(List<ImportKategoriBarangItem> items,
            Long perusahaanId) {
        List<ImportKategoriBarangRowResult> results = new ArrayList<>();
        int success = 0;
        int failed = 0;
        int index = 0;

        for (ImportKategoriBarangItem item : items) {
            index++;
            int rowNumber = (item.getRowNumber() != null) ? item.getRowNumber() : index;

            try {
                KategoriBarangResponse saved = processor.saveOne(item, perusahaanId);
                success++;
                results.add(ImportKategoriBarangRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(true)
                        .nama(saved.getNama())
                        .message("Berhasil ditambahkan")
                        .build());
            } catch (Exception e) {
                // Catch Exception, bukan hanya IllegalArgumentException: pelanggaran
                // constraint muncul sebagai DataIntegrityViolationException saat flush,
                // yaitu dari call-site ini, bukan dari dalam saveOne.
                failed++;
                log.warn("Impor kategori barang gagal pada baris {} ({}): {}", rowNumber, item.getNama(),
                        e.getMessage());
                results.add(ImportKategoriBarangRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(false)
                        .nama(item.getNama())
                        .message(safeMessage(e))
                        .build());
            }
        }

        return ImportKategoriBarangResponse.builder()
                .totalRows(items.size())
                .successCount(success)
                .failedCount(failed)
                .results(results)
                .build();
    }

    private String safeMessage(Exception e) {
        boolean userFacing = e instanceof IllegalArgumentException
                || e instanceof BusinessException
                || e instanceof ResourceNotFoundException;
        if (userFacing && e.getMessage() != null && !e.getMessage().isBlank()) {
            return e.getMessage();
        }
        return "Gagal menyimpan kategori barang (kesalahan sistem)";
    }
}
