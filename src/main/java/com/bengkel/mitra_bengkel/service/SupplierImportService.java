package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.supplier.ImportSupplierItem;
import com.bengkel.mitra_bengkel.dto.supplier.ImportSupplierResponse;
import com.bengkel.mitra_bengkel.dto.supplier.ImportSupplierRowResult;
import com.bengkel.mitra_bengkel.dto.supplier.SupplierResponse;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orkestrator impor massal supplier: memproses baris satu per satu lewat
 * {@link SupplierImportProcessor} dan mengumpulkan laporan per baris.
 *
 * <p>
 * <b>Class ini sengaja TIDAK diberi {@code @Transactional}</b> (pola sama dengan
 * {@code BarangImportService}). Kalau ada transaksi di sini, transaksi per baris
 * milik processor akan menjadi transaksi bersarang dari satu transaksi induk, dan
 * kegagalan satu baris tetap bisa meracuni commit akhir. Loop harus berjalan tanpa
 * transaksi supaya tiap {@code REQUIRES_NEW} benar-benar berdiri sendiri.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierImportService {

    private final SupplierImportProcessor processor;

    public ImportSupplierResponse importSupplier(List<ImportSupplierItem> items, Long perusahaanId, Long cabangId) {
        List<ImportSupplierRowResult> results = new ArrayList<>();
        int success = 0;
        int failed = 0;
        int index = 0;

        for (ImportSupplierItem item : items) {
            index++;
            int rowNumber = (item.getRowNumber() != null) ? item.getRowNumber() : index;

            try {
                SupplierResponse saved = processor.saveOne(item, perusahaanId, cabangId);
                success++;
                results.add(ImportSupplierRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(true)
                        .kodeSupplier(saved.getKodeSupplier())
                        .namaSupplier(saved.getNamaSupplier())
                        .message("Berhasil ditambahkan")
                        .build());
            } catch (Exception e) {
                // Catch Exception, bukan hanya IllegalArgumentException: pelanggaran
                // constraint muncul sebagai DataIntegrityViolationException saat flush,
                // yaitu dari call-site ini, bukan dari dalam saveOne.
                failed++;
                log.warn("Impor supplier gagal pada baris {} ({}): {}", rowNumber, item.getNamaSupplier(),
                        e.getMessage());
                results.add(ImportSupplierRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(false)
                        .namaSupplier(item.getNamaSupplier())
                        .message(safeMessage(e))
                        .build());
            }
        }

        return ImportSupplierResponse.builder()
                .totalRows(items.size())
                .successCount(success)
                .failedCount(failed)
                .results(results)
                .build();
    }

    /**
     * Hanya pesan dari exception yang memang sudah user-facing yang diteruskan ke
     * browser. Sisanya diringkas supaya teks SQL / stack detail tidak bocor.
     */
    private String safeMessage(Exception e) {
        boolean userFacing = e instanceof IllegalArgumentException
                || e instanceof BusinessException
                || e instanceof ResourceNotFoundException;
        if (userFacing && e.getMessage() != null && !e.getMessage().isBlank()) {
            return e.getMessage();
        }
        return "Gagal menyimpan supplier (kesalahan sistem)";
    }
}
