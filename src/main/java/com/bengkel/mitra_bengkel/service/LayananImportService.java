package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.layanan.ImportLayananItem;
import com.bengkel.mitra_bengkel.dto.layanan.ImportLayananResponse;
import com.bengkel.mitra_bengkel.dto.layanan.ImportLayananRowResult;
import com.bengkel.mitra_bengkel.dto.layanan.LayananResponse;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orkestrator impor massal layanan: memproses baris satu per satu lewat
 * {@link LayananImportProcessor} dan mengumpulkan laporan per baris.
 *
 * <p>
 * <b>Class ini sengaja TIDAK diberi {@code @Transactional}</b> (pola sama dengan
 * {@code BarangImportService}/{@code SupplierImportService}). Kalau ada transaksi
 * di sini, transaksi per baris milik processor akan menjadi transaksi bersarang
 * dari satu transaksi induk, dan kegagalan satu baris tetap bisa meracuni commit
 * akhir. Loop harus berjalan tanpa transaksi supaya tiap {@code REQUIRES_NEW}
 * benar-benar berdiri sendiri.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LayananImportService {

    private final LayananImportProcessor processor;

    public ImportLayananResponse importLayanan(List<ImportLayananItem> items, Long perusahaanId, Long cabangId) {
        List<ImportLayananRowResult> results = new ArrayList<>();
        int success = 0;
        int failed = 0;
        int index = 0;

        for (ImportLayananItem item : items) {
            index++;
            int rowNumber = (item.getRowNumber() != null) ? item.getRowNumber() : index;

            try {
                LayananResponse saved = processor.saveOne(item, perusahaanId, cabangId);
                success++;
                results.add(ImportLayananRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(true)
                        .kodeLayanan(saved.getKodeLayanan())
                        .namaLayanan(saved.getNamaLayanan())
                        .message("Berhasil ditambahkan")
                        .build());
            } catch (Exception e) {
                // Catch Exception, bukan hanya IllegalArgumentException: pelanggaran
                // constraint muncul sebagai DataIntegrityViolationException saat flush,
                // yaitu dari call-site ini, bukan dari dalam saveOne.
                failed++;
                log.warn("Impor layanan gagal pada baris {} ({}): {}", rowNumber, item.getNamaLayanan(),
                        e.getMessage());
                results.add(ImportLayananRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(false)
                        .namaLayanan(item.getNamaLayanan())
                        .message(safeMessage(e))
                        .build());
            }
        }

        return ImportLayananResponse.builder()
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
        return "Gagal menyimpan layanan (kesalahan sistem)";
    }
}
