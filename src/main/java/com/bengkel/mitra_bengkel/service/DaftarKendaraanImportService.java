package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.DaftarKendaraanResponse;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.ImportDaftarKendaraanItem;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.ImportDaftarKendaraanResponse;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.ImportDaftarKendaraanRowResult;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orkestrator impor massal daftar kendaraan: memproses baris satu per satu lewat
 * {@link DaftarKendaraanImportProcessor} dan mengumpulkan laporan per baris.
 *
 * <p>
 * <b>Class ini sengaja TIDAK diberi {@code @Transactional}</b> (pola sama dengan
 * {@code SupplierImportService}) — supaya tiap {@code REQUIRES_NEW} di processor
 * benar-benar berdiri sendiri, bukan transaksi bersarang dari satu transaksi induk.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DaftarKendaraanImportService {

    private final DaftarKendaraanImportProcessor processor;

    public ImportDaftarKendaraanResponse importDaftarKendaraan(List<ImportDaftarKendaraanItem> items,
            Long perusahaanId) {
        List<ImportDaftarKendaraanRowResult> results = new ArrayList<>();
        int success = 0;
        int failed = 0;
        int index = 0;

        for (ImportDaftarKendaraanItem item : items) {
            index++;
            int rowNumber = (item.getRowNumber() != null) ? item.getRowNumber() : index;

            try {
                DaftarKendaraanResponse saved = processor.saveOne(item, perusahaanId);
                success++;
                results.add(ImportDaftarKendaraanRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(true)
                        .merk(saved.getMerk())
                        .tipe(saved.getTipe())
                        .message("Berhasil ditambahkan")
                        .build());
            } catch (Exception e) {
                // Catch Exception, bukan hanya IllegalArgumentException: pelanggaran
                // constraint muncul sebagai DataIntegrityViolationException saat flush,
                // yaitu dari call-site ini, bukan dari dalam saveOne.
                failed++;
                log.warn("Impor kendaraan gagal pada baris {} ({} {}): {}", rowNumber, item.getMerk(),
                        item.getTipe(), e.getMessage());
                results.add(ImportDaftarKendaraanRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(false)
                        .merk(item.getMerk())
                        .tipe(item.getTipe())
                        .message(safeMessage(e))
                        .build());
            }
        }

        return ImportDaftarKendaraanResponse.builder()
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
        return "Gagal menyimpan kendaraan (kesalahan sistem)";
    }
}
