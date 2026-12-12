package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.barang.ImportBarangItem;
import com.bengkel.mitra_bengkel.dto.barang.ImportBarangResponse;
import com.bengkel.mitra_bengkel.dto.barang.ImportBarangRowResult;
import com.bengkel.mitra_bengkel.entity.Barang;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Orkestrator impor massal barang: memproses baris satu per satu lewat
 * {@link BarangImportProcessor} dan mengumpulkan laporan per baris.
 *
 * <p>
 * <b>Class ini sengaja TIDAK diberi {@code @Transactional}</b> (pola sama dengan
 * {@code TagihanSchedulerService}). Kalau ada transaksi di sini, transaksi per baris
 * milik processor akan menjadi transaksi bersarang dari satu transaksi induk, dan
 * kegagalan satu baris tetap bisa meracuni commit akhir. Loop harus berjalan tanpa
 * transaksi supaya tiap {@code REQUIRES_NEW} benar-benar berdiri sendiri.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BarangImportService {

    private final BarangImportProcessor processor;
    private final BarangService barangService;

    public ImportBarangResponse importBarang(List<ImportBarangItem> items, Long perusahaanId, Long cabangId) {
        List<ImportBarangRowResult> results = new ArrayList<>();
        int success = 0;
        int failed = 0;
        int index = 0;

        for (ImportBarangItem item : items) {
            index++;
            int rowNumber = (item.getRowNumber() != null) ? item.getRowNumber() : index;

            try {
                boolean reuse = detectBarcodeReuse(item, perusahaanId, cabangId);
                Barang saved = processor.saveOne(item, perusahaanId, cabangId);
                success++;
                results.add(ImportBarangRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(true)
                        .kodeBarang(saved.getKodeBarang())
                        .namaBarang(saved.getNamaBarang())
                        .message(reuse
                                ? "Barcode sudah terdaftar — master lama diaktifkan di cabang ini"
                                : "Berhasil ditambahkan")
                        .build());
            } catch (Exception e) {
                // Catch Exception, bukan hanya IllegalArgumentException: pelanggaran
                // constraint muncul sebagai DataIntegrityViolationException saat flush,
                // yaitu dari call-site ini, bukan dari dalam saveOne.
                failed++;
                log.warn("Impor barang gagal pada baris {} ({}): {}", rowNumber, item.getNamaBarang(),
                        e.getMessage());
                results.add(ImportBarangRowResult.builder()
                        .rowNumber(rowNumber)
                        .success(false)
                        .namaBarang(item.getNamaBarang())
                        .message(safeMessage(e))
                        .build());
            }
        }

        return ImportBarangResponse.builder()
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
        return "Gagal menyimpan barang (kesalahan sistem)";
    }

    /**
     * Cek apakah barcode pada baris ini sudah dipakai master lain di tenant. Bila ya,
     * {@code saveBarang} akan mengaktifkan master lama di cabang ini alih-alih membuat
     * master baru — tanpa deteksi ini laporan akan menulis "Berhasil ditambahkan" untuk
     * baris yang sebenarnya tidak menghasilkan barang baru.
     *
     * <p>
     * Kegagalan lookup tidak boleh menggagalkan baris yang baik, jadi error diabaikan.
     */
    private boolean detectBarcodeReuse(ImportBarangItem item, Long perusahaanId, Long cabangId) {
        List<String> barcodes = item.getBarcodes();
        if (barcodes == null || barcodes.isEmpty()) {
            return false;
        }
        try {
            for (String code : barcodes) {
                if (code == null || code.isBlank()) {
                    continue;
                }
                Map<String, Object> lookup = barangService.lookupBarcode(code, perusahaanId, cabangId);
                if (Boolean.TRUE.equals(lookup.get("exists"))) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.debug("Lookup barcode gagal saat impor, diabaikan: {}", e.getMessage());
        }
        return false;
    }
}
