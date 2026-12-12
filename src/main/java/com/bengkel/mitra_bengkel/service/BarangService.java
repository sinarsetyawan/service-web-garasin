package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.entity.Barang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.entity.Satuan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.BarangRepository;
import com.bengkel.mitra_bengkel.repository.BarangBarcodeRepository;
import com.bengkel.mitra_bengkel.repository.BarangStokRepository;
import com.bengkel.mitra_bengkel.entity.BarangBarcode;
import com.bengkel.mitra_bengkel.entity.BarangStok;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import com.bengkel.mitra_bengkel.dto.barang.BarangResponse;
import com.bengkel.mitra_bengkel.dto.barang.CreateBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.UpdateBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.UpdateMasterBarangRequest;
import com.bengkel.mitra_bengkel.repository.SatuanRepository;
import com.bengkel.mitra_bengkel.repository.KategoriBarangRepository;
import com.bengkel.mitra_bengkel.repository.SupplierRepository;
import com.bengkel.mitra_bengkel.repository.StokLogRepository;
import com.bengkel.mitra_bengkel.entity.KategoriBarang;
import com.bengkel.mitra_bengkel.entity.Supplier;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class BarangService {

    private static final Logger log = LoggerFactory.getLogger(BarangService.class);
    private final BarangRepository barangRepository;
    private final BarangBarcodeRepository barangBarcodeRepository;
    private final BarangStokRepository barangStokRepository;
    private final BarangStokService barangStokService;
    private final StokService stokService;
    private final SatuanRepository satuanRepository;
    private final StokLogRepository stokLogRepository;
    private final com.bengkel.mitra_bengkel.service.NomorTransaksiService nomorTransaksiService;
    private final com.bengkel.mitra_bengkel.repository.CabangRepository cabangRepository;
    private final KategoriBarangRepository kategoriBarangRepository;
    private final SupplierRepository supplierRepository;

    /**
     * Mengambil semua data barang
     */
    public List<Barang> getAllBarang(Long perusahaanId, Long cabangId) {
        log.info("Mengambil semua data barang");
        List<Barang> barangList = barangRepository.findAllVisibleInCabang(perusahaanId, cabangId);
        log.info("Berhasil mengambil {} data barang", barangList.size());
        return barangList;
    }

    /**
     * Mengambil barang dengan stok minimum di cabang aktif (dari barang_stok).
     */
    public List<BarangResponse> getBarangStokMinimum(Long perusahaanId, Long cabangId) {
        log.info("Mengambil barang dengan stok minimum");
        List<BarangStok> lowStok = barangStokRepository.findLowStock(perusahaanId, cabangId);
        List<BarangResponse> result = lowStok.stream()
                .map(bs -> mapToResponse(bs.getBarang(), getBarcodesForBarang(bs.getBarang().getId()), bs))
                .collect(Collectors.toList());
        log.info("Ditemukan {} barang dengan stok minimum", result.size());
        return result;
    }

    /**
     * Menyimpan barang baru
     */
    public Barang saveBarang(CreateBarangRequest request, Long perusahaanId, Long cabangId) {
        log.info("Menyimpan barang baru dengan nama: {}", request.getNamaBarang());

        // Fase 3: barcode = identitas per tenant. Jika barcode yang diketik sudah
        // dipakai master lain, gunakan master itu (tanpa kode_barang baru).
        List<String> desiredBarcodes = normalizeBarcodes(request.getBarcodes());
        Barang existingMaster = resolveExistingMasterByBarcode(desiredBarcodes, perusahaanId);
        if (existingMaster != null) {
            return activateMasterInCabang(existingMaster, request, desiredBarcodes, perusahaanId, cabangId);
        }

        String namaBarangTrimmed = request.getNamaBarang() == null ? "" : request.getNamaBarang().trim();
        if (barangRepository.existsByPerusahaan_IdAndNamaBarangIgnoreCase(perusahaanId, namaBarangTrimmed)) {
            throw new BusinessException(
                    "Barang \"" + namaBarangTrimmed + "\" sudah terdaftar di master. "
                            + "Gunakan nama lain, atau aktifkan barang yang sudah ada lewat menu Stok per Cabang.");
        }

        Barang barang = new Barang();
        barang.setNamaBarang(request.getNamaBarang());
        if (request.getKategoriId() != null) {
            KategoriBarang kategori = kategoriBarangRepository.findById(request.getKategoriId())
                    .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));
            barang.setKategori(kategori);
        }

        barang.setHargaBeli(request.getHargaBeli());
        barang.setHargaJual(request.getHargaJual());
        // Fase 2: stok/stokMinimum/lokasiRak tidak lagi di master (pindah ke barang_stok).

        if (request.getSatuanId() != null) {
            Satuan satuan = satuanRepository.findById(request.getSatuanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Satuan tidak ditemukan"));
            barang.setSatuan(satuan);
        }

        barang.setDeskripsi(request.getDeskripsi());

        if (request.getSupplierId() != null) {
            Supplier supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));
            barang.setSupplier(supplier);
        }

        barang.setStatus("AKTIF");

        barang.setIsReminder(request.getIsReminder() != null ? request.getIsReminder() : false);
        barang.setIntervalKm(request.getIntervalKm());
        barang.setIntervalBulan(request.getIntervalBulan());

        User user = new User();
        user.setId(JwtContext.getCurrentUserId());
        barang.setCreatedBy(user);

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        barang.setPerusahaan(perusahaan);

        Barang savedBarang = barangRepository.save(barang);

        // Generate kodeBarang menggunakan NomorTransaksiService
        com.bengkel.mitra_bengkel.entity.Cabang cabangEntity = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        String generatedKode = nomorTransaksiService.generateKode(
                perusahaanId,
                cabangId,
                "BR",
                cabangEntity.getKodeCabang());
        savedBarang.setKodeBarang(generatedKode);

        savedBarang = barangRepository.save(savedBarang);
        log.info("Berhasil menyimpan barang dengan ID: {} dan kode {}", savedBarang.getId(),
                savedBarang.getKodeBarang());

        // Buat baris stok cabang aktif + set stok minimum / lokasi rak / override harga.
        BarangStok barangStok = barangStokService.getOrCreate(savedBarang, cabangId, perusahaanId);
        barangStok.setStokMinimum(request.getStokMinimum() != null ? request.getStokMinimum() : 0);
        barangStok.setLokasiRak(request.getLokasiRak());
        barangStok.setHargaJualOverride(request.getHargaJualOverride());
        barangStok.setHargaBeliOverride(request.getHargaBeliOverride());
        barangStokRepository.save(barangStok);

        // Catat stok awal ke history stok (menulis ke barang_stok via StokService)
        if (request.getStok() != null && request.getStok() > 0) {
            Long userId = JwtContext.getCurrentUserId();
            stokService.recordStokLog(
                    savedBarang.getId(),
                    request.getStok(),
                    null,
                    "STOK_AWAL",
                    savedBarang.getId(),
                    perusahaanId,
                    cabangId,
                    userId);
        }

        // Sinkronkan daftar barcode pabrik (opsional)
        syncBarcodes(savedBarang, request.getBarcodes(), perusahaanId, cabangId);

        return savedBarang;
    }

    /**
     * Mengupdate barang
     */
    public Barang updateBarang(Long id, UpdateBarangRequest request, Long perusahaanId, Long cabangId) {
        log.info("Mengupdate barang dengan ID: {}", id);
        Optional<Barang> existingBarang = barangRepository.findByIdAndPerusahaanId(id, perusahaanId);
        if (existingBarang.isPresent()) {
            Barang barang = existingBarang.get();
            barang.setNamaBarang(request.getNamaBarang());
            if (request.getKategoriId() != null) {
                KategoriBarang kategori = kategoriBarangRepository.findById(request.getKategoriId())
                        .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));
                barang.setKategori(kategori);
            }

            barang.setHargaBeli(request.getHargaBeli());
            barang.setHargaJual(request.getHargaJual());

            if (request.getSatuanId() != null) {
                Satuan satuan = satuanRepository.findById(request.getSatuanId())
                        .orElseThrow(() -> new ResourceNotFoundException("Satuan tidak ditemukan"));
                barang.setSatuan(satuan);
            }

            barang.setDeskripsi(request.getDeskripsi());

            if (request.getSupplierId() != null) {
                Supplier supplier = supplierRepository.findById(request.getSupplierId())
                        .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));
                barang.setSupplier(supplier);
            }

            barang.setStatus(request.getStatus());

            barang.setIsReminder(request.getIsReminder() != null ? request.getIsReminder() : false);
            barang.setIntervalKm(request.getIntervalKm());
            barang.setIntervalBulan(request.getIntervalBulan());

            User user = new User();
            user.setId(JwtContext.getCurrentUserId());
            barang.setUpdatedBy(user);

            Barang updatedBarang = barangRepository.save(barang);

            // Update baris stok cabang aktif: stok minimum, lokasi rak, override harga.
            BarangStok barangStok = barangStokService.getOrCreate(updatedBarang, cabangId, perusahaanId);
            barangStok.setStokMinimum(request.getStokMinimum() != null ? request.getStokMinimum() : 0);
            barangStok.setLokasiRak(request.getLokasiRak());
            barangStok.setHargaJualOverride(request.getHargaJualOverride());
            barangStok.setHargaBeliOverride(request.getHargaBeliOverride());
            barangStokRepository.save(barangStok);

            // Sinkronkan daftar barcode pabrik (opsional; null = tidak diubah)
            syncBarcodes(updatedBarang, request.getBarcodes(), perusahaanId, cabangId);

            // Sesuaikan stok cabang aktif via StokService (ADJUSTMENT).
            if (request.getStok() != null) {
                Long userId = JwtContext.getCurrentUserId();
                stokService.recordStokLog(
                        updatedBarang.getId(),
                        0, // gunakan parameter stokBaru untuk hitung selisih
                        request.getStok(),
                        "ADJUSTMENT",
                        updatedBarang.getId(),
                        perusahaanId,
                        cabangId,
                        userId);
            }
            log.info("Berhasil mengupdate barang dengan ID: {}", id);
            return updatedBarang;
        } else {
            log.warn("Barang dengan ID: {} tidak ditemukan untuk diupdate", id);
            throw new ResourceNotFoundException("Barang tidak ditemukan");
        }
    }

    /**
     * Update field MASTER saja: nama, kategori, harga master, satuan, deskripsi,
     * supplier, status master, reminder, dan barcode. Sengaja TIDAK menyentuh baris
     * barang_stok cabang manapun — dipakai halaman Master Barang agar mengedit master
     * tidak mengubah/menghapus stok, lokasi rak, atau override harga di cabang.
     */
    public Barang updateMasterBarang(Long id, UpdateMasterBarangRequest request, Long perusahaanId, Long cabangId) {
        log.info("Mengupdate MASTER barang dengan ID: {}", id);
        Barang barang = barangRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang tidak ditemukan"));

        barang.setNamaBarang(request.getNamaBarang());
        if (request.getKategoriId() != null) {
            KategoriBarang kategori = kategoriBarangRepository.findById(request.getKategoriId())
                    .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));
            barang.setKategori(kategori);
        }
        barang.setHargaBeli(request.getHargaBeli());
        barang.setHargaJual(request.getHargaJual());
        if (request.getSatuanId() != null) {
            Satuan satuan = satuanRepository.findById(request.getSatuanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Satuan tidak ditemukan"));
            barang.setSatuan(satuan);
        }
        barang.setDeskripsi(request.getDeskripsi());
        if (request.getSupplierId() != null) {
            Supplier supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));
            barang.setSupplier(supplier);
        }
        barang.setStatus(request.getStatus());
        barang.setIsReminder(request.getIsReminder() != null ? request.getIsReminder() : false);
        barang.setIntervalKm(request.getIntervalKm());
        barang.setIntervalBulan(request.getIntervalBulan());

        User user = new User();
        user.setId(JwtContext.getCurrentUserId());
        barang.setUpdatedBy(user);

        Barang updated = barangRepository.save(barang);
        syncBarcodes(updated, request.getBarcodes(), perusahaanId, cabangId);
        log.info("Berhasil mengupdate MASTER barang dengan ID: {}", id);
        return updated;
    }

    /**
     * "Menghapus" barang dari cabang aktif = SOFT-DELETE.
     * Master tidak pernah dihapus permanen (mencegah data transaksi menggantung
     * & master hilang). Cukup menonaktifkan baris stok cabang caller sehingga
     * barang lenyap dari daftar cabang itu (visibilitas = barang_stok AKTIF),
     * namun master & cabang lain tetap utuh dan bisa diaktifkan kembali.
     */
    public boolean deleteBarang(Long id, Long perusahaanId, Long cabangId) {
        log.info("Menonaktifkan barang ID: {} di cabang {}", id, cabangId);
        barangRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang tidak ditemukan"));

        barangStokRepository.findByBarangIdAndCabangId(id, cabangId).ifPresent(bs -> {
            bs.setStatus("NON_AKTIF");
            barangStokRepository.save(bs);
        });
        log.info("Barang ID: {} dinonaktifkan di cabang {}", id, cabangId);
        return false; // tidak pernah hard-delete
    }

    /**
     * Kebalikan deleteBarang: aktifkan kembali barang di cabang aktif dengan men-set
     * baris barang_stok cabang → AKTIF (dibuat bila belum ada). Field stok/override
     * lain tidak diubah. Dipakai tombol "Aktifkan" di halaman Data Barang.
     */
    public Barang activateBarangDiCabang(Long id, Long perusahaanId, Long cabangId) {
        Barang barang = barangRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang tidak ditemukan"));
        BarangStok bs = barangStokService.getOrCreate(barang, cabangId, perusahaanId);
        bs.setStatus("AKTIF");
        barangStokRepository.save(bs);
        log.info("Barang ID: {} diaktifkan di cabang {}", id, cabangId);
        return barang;
    }

    /**
     * Mengambil semua barang dengan pagination
     */
    public PaginationResponse<BarangResponse> getAllBarangWithPagination(int page, int perPage,
            String search, String status, Long perusahaanId, Long cabangId) {
        log.info("Mengambil barang dengan pagination - page: {}, perPage: {}, search: {}, status: {}", page, perPage,
                search, status);
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<Barang> barangPage;

        String statusStr = (status != null && !status.trim().isEmpty()) ? status : null;

        if (search != null && !search.trim().isEmpty()) {
            barangPage = barangRepository.searchByKeywordAndTenantAndStatus(search, perusahaanId, cabangId,
                    statusStr, pageable);
        } else {
            barangPage = barangRepository.findAllByPerusahaanIdAndCabangIdAndStatus(perusahaanId, cabangId,
                    statusStr, pageable);
        }

        List<Long> barangIds = barangPage.getContent().stream()
                .map(Barang::getId)
                .collect(Collectors.toList());
        Map<Long, List<String>> barcodeMap = loadBarcodeMap(barangIds);
        Map<Long, BarangStok> stokMap = loadStokMap(barangIds, cabangId);

        List<BarangResponse> data = barangPage.getContent().stream()
                .map(b -> mapToResponse(b, barcodeMap.getOrDefault(b.getId(), Collections.emptyList()),
                        stokMap.get(b.getId())))
                .collect(Collectors.toList());

        PaginationResponse<BarangResponse> response = PaginationResponse.<BarangResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(barangPage.getTotalElements())
                .totalPages(barangPage.getTotalPages())
                .hasNext(barangPage.hasNext())
                .hasPrevious(barangPage.hasPrevious())
                .build();

        log.info("Berhasil mengambil {} barang dari total {} barang", data.size(), barangPage.getTotalElements());
        return response;
    }

    /**
     * Mengambil SEMUA master barang per-perusahaan (lintas cabang) dengan pagination.
     * Berbeda dari getAllBarangWithPagination: TIDAK menyaring berdasarkan barang_stok
     * cabang aktif, sehingga barang yang non-aktif/belum ada di cabang tetap muncul dan
     * bisa dikelola (dipakai halaman Master Barang). Filter status = b.status (master).
     * Stok/harga cabang aktif tetap disertakan bila ada (untuk info & flag aktifDiCabangIni).
     */
    public PaginationResponse<BarangResponse> getAllMasterBarangWithPagination(int page, int perPage,
            String search, String status, Long perusahaanId, Long cabangId) {
        log.info("Mengambil master barang - page: {}, perPage: {}, search: {}, status: {}", page, perPage,
                search, status);
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<Barang> barangPage;

        String statusStr = (status != null && !status.trim().isEmpty()) ? status : null;

        if (search != null && !search.trim().isEmpty()) {
            barangPage = barangRepository.searchMasterByKeywordAndPerusahaanIdAndStatus(search, perusahaanId,
                    statusStr, pageable);
        } else {
            barangPage = barangRepository.findAllMasterByPerusahaanIdAndStatus(perusahaanId, statusStr, pageable);
        }

        List<Long> barangIds = barangPage.getContent().stream()
                .map(Barang::getId)
                .collect(Collectors.toList());
        Map<Long, List<String>> barcodeMap = loadBarcodeMap(barangIds);
        Map<Long, BarangStok> stokMap = loadStokMap(barangIds, cabangId);

        List<BarangResponse> data = barangPage.getContent().stream()
                .map(b -> mapToResponse(b, barcodeMap.getOrDefault(b.getId(), Collections.emptyList()),
                        stokMap.get(b.getId())))
                .collect(Collectors.toList());

        return PaginationResponse.<BarangResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(barangPage.getTotalElements())
                .totalPages(barangPage.getTotalPages())
                .hasNext(barangPage.hasNext())
                .hasPrevious(barangPage.hasPrevious())
                .build();
    }

    /** Bangun response barang lengkap dengan stok/harga cabang aktif (dipakai controller). */
    public BarangResponse buildResponse(Barang barang, Long cabangId) {
        BarangStok stok = barangStokRepository.findByBarangIdAndCabangId(barang.getId(), cabangId).orElse(null);
        return mapToResponse(barang, getBarcodesForBarang(barang.getId()), stok);
    }

    private BarangResponse mapToResponse(Barang barang, List<String> barcodes, BarangStok stok) {
        BigDecimal jualOverride = stok != null ? stok.getHargaJualOverride() : null;
        BigDecimal beliOverride = stok != null ? stok.getHargaBeliOverride() : null;
        BigDecimal hargaJualEfektif = jualOverride != null ? jualOverride : barang.getHargaJual();
        BigDecimal hargaBeliEfektif = beliOverride != null ? beliOverride : barang.getHargaBeli();

        String namaOverride = stok != null && stok.getNamaOverride() != null && !stok.getNamaOverride().isBlank()
                ? stok.getNamaOverride() : null;
        String namaEfektif = namaOverride != null ? namaOverride : barang.getNamaBarang();

        return BarangResponse.builder()
                .id(barang.getId())
                .kodeBarang(barang.getKodeBarang())
                .namaBarang(namaEfektif)
                .namaBarangMaster(barang.getNamaBarang())
                .namaOverride(namaOverride)
                .kategoriId(barang.getKategori() != null ? barang.getKategori().getId() : null)
                .kategoriNama(barang.getKategori() != null ? barang.getKategori().getNama() : null)
                .hargaBeli(hargaBeliEfektif)
                .hargaJual(hargaJualEfektif)
                .hargaBeliMaster(barang.getHargaBeli())
                .hargaJualMaster(barang.getHargaJual())
                .hargaBeliOverride(beliOverride)
                .hargaJualOverride(jualOverride)
                .stok(stok != null && stok.getStok() != null ? stok.getStok() : 0)
                .stokMinimum(stok != null && stok.getStokMinimum() != null ? stok.getStokMinimum() : 0)
                .lokasiRak(stok != null ? stok.getLokasiRak() : null)
                .satuanId(barang.getSatuan() != null ? barang.getSatuan().getId() : null)
                .satuanNama(barang.getSatuan() != null ? barang.getSatuan().getNamaSatuan() : null)
                .deskripsi(barang.getDeskripsi())
                .supplierId(barang.getSupplier() != null ? barang.getSupplier().getId() : null)
                .supplierNama(barang.getSupplier() != null ? barang.getSupplier().getNamaSupplier() : null)
                .status(barang.getStatus())
                .isReminder(barang.getIsReminder())
                .intervalKm(barang.getIntervalKm())
                .intervalBulan(barang.getIntervalBulan())
                .createdAt(barang.getCreatedAt())
                .updatedAt(barang.getUpdatedAt())
                .barcodes(barcodes)
                .aktifDiCabangIni(stok != null && "AKTIF".equals(stok.getStatus()))
                .statusCabang(stok != null ? stok.getStatus() : null)
                .build();
    }

    /** Batch-load baris stok cabang untuk banyak barang (hindari N+1 saat listing). */
    private Map<Long, BarangStok> loadStokMap(Collection<Long> barangIds, Long cabangId) {
        if (barangIds == null || barangIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return barangStokRepository.findByBarangIdInAndCabangId(barangIds, cabangId).stream()
                .collect(Collectors.toMap(bs -> bs.getBarang().getId(), bs -> bs, (a, b) -> a));
    }

    // ── Barcode helpers ─────────────────────────────────────────────────────

    /** Ambil daftar barcode satu barang, barcode utama diletakkan paling depan. */
    public List<String> getBarcodesForBarang(Long barangId) {
        return barangBarcodeRepository.findByBarangId(barangId).stream()
                .sorted(barcodeOrder())
                .map(BarangBarcode::getBarcode)
                .collect(Collectors.toList());
    }

    /** Batch-load barcode untuk banyak barang sekaligus (hindari N+1 saat listing). */
    private Map<Long, List<String>> loadBarcodeMap(Collection<Long> barangIds) {
        if (barangIds == null || barangIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return barangBarcodeRepository.findByBarangIdIn(barangIds).stream()
                .sorted(barcodeOrder())
                .collect(Collectors.groupingBy(
                        bb -> bb.getBarang().getId(),
                        Collectors.mapping(BarangBarcode::getBarcode, Collectors.toList())));
    }

    private Comparator<BarangBarcode> barcodeOrder() {
        return Comparator
                .comparing((BarangBarcode b) -> Boolean.TRUE.equals(b.getIsPrimary()) ? 0 : 1)
                .thenComparing(BarangBarcode::getId);
    }

    /**
     * Sinkronkan daftar barcode sebuah barang dengan request.
     * null = tidak diubah (kompatibilitas request lama). List kosong = hapus semua.
     * Elemen pertama daftar menjadi barcode utama (is_primary = true).
     */
    private void syncBarcodes(Barang barang, List<String> requested, Long perusahaanId, Long cabangId) {
        if (requested == null) {
            return;
        }
        List<String> desired = requested.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());

        List<BarangBarcode> existing = barangBarcodeRepository.findByBarangId(barang.getId());
        java.util.Set<String> existingCodes = existing.stream()
                .map(BarangBarcode::getBarcode)
                .collect(Collectors.toSet());

        // Hapus barcode yang tidak lagi ada di daftar
        for (BarangBarcode bb : existing) {
            if (!desired.contains(bb.getBarcode())) {
                barangBarcodeRepository.delete(bb);
            }
        }

        // Tambah barcode baru; tolak jika sudah dipakai barang LAIN di tenant ini
        for (String code : desired) {
            if (existingCodes.contains(code)) {
                continue;
            }
            barangBarcodeRepository.findByPerusahaanIdAndBarcode(perusahaanId, code).ifPresent(conflict -> {
                if (conflict.getBarang() == null || !conflict.getBarang().getId().equals(barang.getId())) {
                    throw new IllegalArgumentException(
                            "Barcode '" + code + "' sudah dipakai barang lain di perusahaan ini");
                }
            });
            BarangBarcode bb = new BarangBarcode();
            bb.setBarang(barang);
            bb.setBarcode(code);
            bb.setPerusahaanId(perusahaanId);
            bb.setCabangId(cabangId);
            bb.setIsPrimary(false);
            barangBarcodeRepository.save(bb);
        }

        // Tetapkan barcode utama = elemen pertama daftar
        String primaryCode = desired.isEmpty() ? null : desired.get(0);
        for (BarangBarcode bb : barangBarcodeRepository.findByBarangId(barang.getId())) {
            boolean shouldBePrimary = bb.getBarcode().equals(primaryCode);
            if (!Boolean.valueOf(shouldBePrimary).equals(bb.getIsPrimary())) {
                bb.setIsPrimary(shouldBePrimary);
                barangBarcodeRepository.save(bb);
            }
        }
    }

    // ── Fase 3: reuse master by barcode ──────────────────────────────────────

    private List<String> normalizeBarcodes(List<String> requested) {
        if (requested == null) return Collections.emptyList();
        return requested.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /** Cari master existing berdasarkan barcode (unik per tenant). Null bila tak ada. */
    private Barang resolveExistingMasterByBarcode(List<String> barcodes, Long perusahaanId) {
        Barang found = null;
        for (String code : barcodes) {
            Optional<BarangBarcode> bb = barangBarcodeRepository.findByPerusahaanIdAndBarcode(perusahaanId, code);
            if (bb.isPresent() && bb.get().getBarang() != null) {
                Barang m = bb.get().getBarang();
                if (found == null) {
                    found = m;
                } else if (!found.getId().equals(m.getId())) {
                    throw new IllegalArgumentException(
                            "Barcode yang dimasukkan mengarah ke lebih dari satu barang berbeda. Periksa kembali.");
                }
            }
        }
        return found;
    }

    /** Aktifkan master yang sudah ada di cabang aktif (reuse kode_barang). */
    private Barang activateMasterInCabang(Barang master, CreateBarangRequest request,
            List<String> desiredBarcodes, Long perusahaanId, Long cabangId) {
        log.info("Reuse master id={} kode={} untuk cabang {}", master.getId(), master.getKodeBarang(), cabangId);

        BarangStok bs = barangStokService.getOrCreate(master, cabangId, perusahaanId);
        bs.setStokMinimum(request.getStokMinimum() != null ? request.getStokMinimum() : 0);
        bs.setLokasiRak(request.getLokasiRak());
        bs.setHargaJualOverride(request.getHargaJualOverride());
        bs.setHargaBeliOverride(request.getHargaBeliOverride());
        bs.setStatus("AKTIF");
        // Nama yang diketik menjadi override cabang bila berbeda dari nama master.
        String namaKetik = request.getNamaBarang() != null ? request.getNamaBarang().trim() : null;
        if (namaKetik != null && !namaKetik.isEmpty() && !namaKetik.equals(master.getNamaBarang())) {
            bs.setNamaOverride(namaKetik);
        }
        barangStokRepository.save(bs);

        if (request.getStok() != null && request.getStok() > 0) {
            stokService.recordStokLog(master.getId(), request.getStok(), null, "STOK_AWAL", master.getId(),
                    perusahaanId, cabangId, JwtContext.getCurrentUserId());
        }

        // Tambahkan barcode baru ke master (gabungan barcode lama + yang diketik).
        List<String> merged = new ArrayList<>(getBarcodesForBarang(master.getId()));
        for (String c : desiredBarcodes) {
            if (!merged.contains(c)) merged.add(c);
        }
        syncBarcodes(master, merged, perusahaanId, cabangId);

        return master;
    }

    /** Deteksi barcode existing lintas cabang di tenant (untuk peringatan di form). */
    public Map<String, Object> lookupBarcode(String barcode, Long perusahaanId, Long cabangId) {
        String code = barcode == null ? "" : barcode.trim();
        Map<String, Object> result = new java.util.HashMap<>();
        Optional<BarangBarcode> bb = code.isEmpty()
                ? Optional.empty()
                : barangBarcodeRepository.findByPerusahaanIdAndBarcode(perusahaanId, code);
        if (bb.isEmpty() || bb.get().getBarang() == null) {
            result.put("exists", false);
            return result;
        }
        Barang master = bb.get().getBarang();
        result.put("exists", true);
        result.put("barangId", master.getId());
        result.put("kodeBarang", master.getKodeBarang());
        result.put("namaBarangMaster", master.getNamaBarang());
        result.put("stockedInThisCabang",
                barangStokRepository.findByBarangIdAndCabangId(master.getId(), cabangId).isPresent());
        return result;
    }

    // ── Stok per cabang ─────────────────────────────────────────────────────

    /** Daftar baris stok master ini di seluruh cabang. */
    public List<com.bengkel.mitra_bengkel.dto.barang.BarangStokCabangResponse> getStokPerCabang(
            Long barangId, Long perusahaanId) {
        barangRepository.findByIdAndPerusahaanId(barangId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang tidak ditemukan"));
        return barangStokRepository.findByBarangId(barangId).stream()
                .map(this::toStokCabangResponse)
                .collect(Collectors.toList());
    }

    /** Upsert baris stok untuk sebuah cabang (aktivasi / atur stok di cabang lain). */
    public com.bengkel.mitra_bengkel.dto.barang.BarangStokCabangResponse upsertStokCabang(
            Long barangId,
            com.bengkel.mitra_bengkel.dto.barang.UpsertBarangStokCabangRequest request,
            Long perusahaanId) {
        Barang barang = barangRepository.findByIdAndPerusahaanId(barangId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang tidak ditemukan"));
        Long targetCabangId = request.getCabangId();
        enforceOwnCabang(targetCabangId);
        Cabang cabang = cabangRepository.findById(targetCabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        if (cabang.getPerusahaan() == null || !perusahaanId.equals(cabang.getPerusahaan().getId())) {
            throw new IllegalArgumentException("Cabang tidak berada di perusahaan ini");
        }

        BarangStok bs = barangStokService.getOrCreate(barang, targetCabangId, perusahaanId);
        bs.setStokMinimum(request.getStokMinimum() != null ? request.getStokMinimum() : 0);
        bs.setLokasiRak(request.getLokasiRak());
        bs.setHargaJualOverride(request.getHargaJualOverride());
        bs.setHargaBeliOverride(request.getHargaBeliOverride());
        String namaOverride = request.getNamaOverride() != null ? request.getNamaOverride().trim() : null;
        bs.setNamaOverride(namaOverride != null && !namaOverride.isEmpty() ? namaOverride : null);
        bs.setStatus(request.getStatus() != null ? request.getStatus() : "AKTIF");
        barangStokRepository.save(bs);

        if (request.getStok() != null) {
            stokService.recordStokLog(barangId, 0, request.getStok(), "ADJUSTMENT", barangId,
                    perusahaanId, targetCabangId, JwtContext.getCurrentUserId());
        }

        BarangStok fresh = barangStokRepository.findByBarangIdAndCabangId(barangId, targetCabangId)
                .orElse(bs);
        return toStokCabangResponse(fresh);
    }

    /** Nonaktifkan ketersediaan barang di sebuah cabang (soft-delete baris stok). */
    public void deleteStokCabang(Long barangId, Long cabangId, Long perusahaanId) {
        enforceOwnCabang(cabangId);
        barangRepository.findByIdAndPerusahaanId(barangId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Barang tidak ditemukan"));
        barangStokRepository.findByBarangIdAndCabangId(barangId, cabangId).ifPresent(bs -> {
            bs.setStatus("NON_AKTIF");
            barangStokRepository.save(bs);
        });
    }

    /** Tiap cabang hanya boleh mengelola stoknya sendiri; SuperAdmin (tanpa cabang) bebas. */
    private void enforceOwnCabang(Long targetCabangId) {
        Long caller = JwtContext.getCurrentCabangId();
        if (caller != null && !caller.equals(targetCabangId)) {
            throw new IllegalArgumentException("Anda hanya dapat mengelola stok cabang Anda sendiri");
        }
    }

    private com.bengkel.mitra_bengkel.dto.barang.BarangStokCabangResponse toStokCabangResponse(BarangStok bs) {
        return com.bengkel.mitra_bengkel.dto.barang.BarangStokCabangResponse.builder()
                .cabangId(bs.getCabang() != null ? bs.getCabang().getId() : null)
                .namaCabang(bs.getCabang() != null ? bs.getCabang().getNamaCabang() : null)
                .kodeCabang(bs.getCabang() != null ? bs.getCabang().getKodeCabang() : null)
                .namaOverride(bs.getNamaOverride())
                .stok(bs.getStok())
                .stokMinimum(bs.getStokMinimum())
                .lokasiRak(bs.getLokasiRak())
                .hargaJualOverride(bs.getHargaJualOverride())
                .hargaBeliOverride(bs.getHargaBeliOverride())
                .status(bs.getStatus())
                .build();
    }

    /** Cari satu barang berdasarkan barcode persis (untuk scan di kasir). */
    public BarangResponse findByBarcode(String barcode, Long perusahaanId, Long cabangId) {
        String code = barcode == null ? "" : barcode.trim();
        BarangBarcode bb = barangBarcodeRepository.findByPerusahaanIdAndBarcode(perusahaanId, code)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Barang dengan barcode '" + code + "' tidak ditemukan"));
        Barang barang = bb.getBarang();
        if (barang == null) {
            throw new ResourceNotFoundException("Barang dengan barcode '" + code + "' tidak ditemukan");
        }
        return buildResponse(barang, cabangId);
    }

}