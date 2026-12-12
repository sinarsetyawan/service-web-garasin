package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.entity.Barang;
import com.bengkel.mitra_bengkel.service.BarangImportService;
import com.bengkel.mitra_bengkel.service.BarangService;

import com.bengkel.mitra_bengkel.dto.barang.BarangResponse;
import com.bengkel.mitra_bengkel.dto.barang.BarangStokCabangResponse;
import com.bengkel.mitra_bengkel.dto.barang.BulkCreateBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.CreateBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.ImportBarangResponse;
import com.bengkel.mitra_bengkel.dto.barang.UpdateBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.UpdateMasterBarangRequest;
import com.bengkel.mitra_bengkel.dto.barang.UpsertBarangStokCabangRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/barang")
@RequiredArgsConstructor
@Tag(name = "Barang API", description = "API untuk mengelola data barang bengkel")
public class BarangController {

    private static final Logger log = LoggerFactory.getLogger(BarangController.class);
    private final BarangService barangService;
    private final BarangImportService barangImportService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_BARANG_DATA", "TRANSAKSI_CREATE"})
    @Operation(summary = "Mengambil semua data barang dengan pagination", description = "Endpoint untuk mengambil semua data barang dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<BarangResponse>>> getAllBarang(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getAllBarang - page: {}, perPage: {}, search: {}, status: {}, perusahaanId: {}, cabangId: {}",
                page,
                perPage, search, status, perusahaanId, cabangId);
        PaginationResponse<BarangResponse> paginationResponse = barangService.getAllBarangWithPagination(page,
                perPage, search, status, perusahaanId, cabangId);
        log.info("Response getAllBarang: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data barang", paginationResponse));
    }

    @GetMapping("/master")
    @JwtRequired(permissions = {"MENU_MASTER_BARANG"})
    @Operation(summary = "Mengambil semua master barang (lintas cabang)", description = "Daftar master barang per-perusahaan tanpa menyaring status stok cabang; untuk halaman Master Barang")
    public ResponseEntity<BaseResponse<PaginationResponse<BarangResponse>>> getAllMasterBarang(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getAllMasterBarang - page: {}, perPage: {}, search: {}, status: {}, perusahaanId: {}",
                page, perPage, search, status, perusahaanId);
        PaginationResponse<BarangResponse> paginationResponse = barangService.getAllMasterBarangWithPagination(page,
                perPage, search, status, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil master barang", paginationResponse));
    }

    @GetMapping("/by-barcode")
    @JwtRequired(permissions = {"MENU_BARANG_DATA", "TRANSAKSI_CREATE"})
    @Operation(summary = "Cari barang berdasarkan barcode", description = "Lookup persis satu barang berdasarkan nomor barcode pabrik (untuk scan di kasir)")
    public ResponseEntity<BaseResponse<BarangResponse>> getBarangByBarcode(
            @RequestParam("barcode") String barcode) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request getBarangByBarcode - barcode: {}, perusahaanId: {}, cabangId: {}", barcode, perusahaanId,
                cabangId);
        BarangResponse response = barangService.findByBarcode(barcode, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Barang ditemukan", response));
    }

    @GetMapping("/lookup-barcode")
    @JwtRequired(permissions = {"MENU_BARANG_DATA", "BARANG_CREATE"})
    @Operation(summary = "Deteksi barcode existing di tenant", description = "Cek apakah barcode sudah dipakai master lain (lintas cabang) untuk peringatan di form")
    public ResponseEntity<BaseResponse<java.util.Map<String, Object>>> lookupBarcode(
            @RequestParam("barcode") String barcode) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        java.util.Map<String, Object> data = barangService.lookupBarcode(barcode, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("OK", data));
    }

    @GetMapping("/stok-minimum")
    @JwtRequired(permissions = {"MENU_BARANG_DATA", "TRANSAKSI_CREATE"})
    @Operation(summary = "Mengambil barang dengan stok minimum", description = "Endpoint untuk mengambil barang yang stoknya sudah mencapai batas minimum")
    public ResponseEntity<BaseResponse<List<BarangResponse>>> getBarangStokMinimum() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request getBarangStokMinimum - perusahaanId: {}", perusahaanId);
        List<BarangResponse> responseList = barangService.getBarangStokMinimum(perusahaanId, cabangId);

        log.info("Response getBarangStokMinimum: {} data ditemukan", responseList.size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data barang stok minimum", responseList));
    }

    @PostMapping
    @JwtRequired(permissions = {"BARANG_CREATE"})
    @Operation(summary = "Menambah barang baru", description = "Endpoint untuk menambah barang baru ke database")
    public ResponseEntity<BaseResponse<BarangResponse>> createBarang(
            @Parameter(description = "Data barang baru", required = true) @Valid @RequestBody CreateBarangRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request createBarang payload: {}", request);
        Barang savedBarang = barangService.saveBarang(request, perusahaanId, cabangId);

        BarangResponse response = barangService.buildResponse(savedBarang, cabangId);

        log.info("Response createBarang: Barang berhasil dibuat dengan ID {}", savedBarang.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah barang baru", response));
    }

    /**
     * Impor massal barang.
     *
     * <p>
     * <b>Selalu membalas HTTP 200</b>, bahkan bila semua baris gagal. Kegagalan
     * sebagian adalah hasil normal sebuah impor, bukan error transport — dan api
     * client di frontend membuang response body pada status non-2xx, sehingga status
     * selain 200 akan menghancurkan laporan per baris. Jangan diubah ke 207/400.
     *
     * <p>
     * Satu request bulk hanya memakan satu token rate-limit tulis (lihat
     * {@code JwtInterceptor}), sedangkan memanggil {@code POST /api/barang} berulang
     * akan kena 429 pada baris ke-101 di tiap jendela 60 detik.
     */
    @PostMapping("/bulk")
    @JwtRequired(permissions = {"BARANG_CREATE"})
    @Operation(summary = "Impor banyak barang sekaligus", description = "Menyimpan banyak barang dalam satu request. Setiap baris diproses dalam transaksi terpisah sehingga baris yang gagal tidak membatalkan baris lain. Selalu mengembalikan 200 dengan laporan per baris.")
    public ResponseEntity<BaseResponse<ImportBarangResponse>> bulkCreateBarang(
            @Parameter(description = "Daftar barang yang akan diimpor", required = true) @Valid @RequestBody BulkCreateBarangRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request bulkCreateBarang - {} baris, perusahaanId: {}, cabangId: {}",
                request.getItems().size(), perusahaanId, cabangId);
        ImportBarangResponse result = barangImportService.importBarang(request.getItems(), perusahaanId, cabangId);
        log.info("Response bulkCreateBarang: {} berhasil, {} gagal", result.getSuccessCount(),
                result.getFailedCount());

        return ResponseEntity.ok(BaseResponse.success(
                String.format("Impor selesai: %d berhasil, %d gagal", result.getSuccessCount(),
                        result.getFailedCount()),
                result));
    }

    @PostMapping("/update-barang")
    @JwtRequired(permissions = {"BARANG_UPDATE"})
    @Operation(summary = "Mengupdate barang", description = "Endpoint untuk mengupdate data barang berdasarkan ID")
    public ResponseEntity<BaseResponse<BarangResponse>> updateBarang(
            @Parameter(description = "Data barang yang akan diupdate", required = true) @Valid @RequestBody UpdateBarangRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        Long id = request.getId();
        log.info("Request updateBarang - id: {}, payload: {}", id, request);
        Barang updatedBarang = barangService.updateBarang(id, request, perusahaanId, cabangId);

        BarangResponse response = barangService.buildResponse(updatedBarang, cabangId);

        log.info("Response updateBarang: Barang berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate barang", response));
    }

    @PostMapping("/master/update")
    @JwtRequired(permissions = {"BARANG_UPDATE"})
    @Operation(summary = "Update master barang (tanpa mengubah stok cabang)", description = "Mengubah field master saja; baris stok/override per cabang tidak disentuh")
    public ResponseEntity<BaseResponse<BarangResponse>> updateMasterBarang(
            @Valid @RequestBody UpdateMasterBarangRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request updateMasterBarang - id: {}", request.getId());
        Barang updated = barangService.updateMasterBarang(request.getId(), request, perusahaanId, cabangId);
        BarangResponse response = barangService.buildResponse(updated, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate master barang", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"BARANG_DELETE"})
    @Operation(summary = "Menghapus barang", description = "Endpoint untuk menghapus barang berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteBarang(
            @Parameter(description = "ID barang", required = true) @PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request deleteBarang - id: {}, perusahaanId: {}", id, perusahaanId);
        barangService.deleteBarang(id, perusahaanId, cabangId);
        String message = "Barang dinonaktifkan di cabang ini";
        log.info("Response deleteBarang: {}", message);
        return ResponseEntity.ok(BaseResponse.success(message, null));
    }

    @PostMapping("/{id}/aktifkan")
    @JwtRequired(permissions = {"BARANG_UPDATE"})
    @Operation(summary = "Aktifkan kembali barang di cabang ini", description = "Menyetel baris stok cabang aktif menjadi AKTIF (kebalikan dari nonaktifkan)")
    public ResponseEntity<BaseResponse<BarangResponse>> aktifkanBarang(
            @PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));

        log.info("Request aktifkanBarang - id: {}, cabangId: {}", id, cabangId);
        Barang barang = barangService.activateBarangDiCabang(id, perusahaanId, cabangId);
        BarangResponse response = barangService.buildResponse(barang, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Barang diaktifkan di cabang ini", response));
    }

    // ── Stok per cabang ──────────────────────────────────────────────────────

    @GetMapping("/{id}/stok-cabang")
    @JwtRequired(permissions = {"MENU_BARANG_DATA"})
    @Operation(summary = "Daftar stok barang per cabang", description = "Semua baris stok master ini di seluruh cabang")
    public ResponseEntity<BaseResponse<List<BarangStokCabangResponse>>> getStokPerCabang(
            @PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        List<BarangStokCabangResponse> data = barangService.getStokPerCabang(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil stok per cabang", data));
    }

    @PostMapping("/{id}/stok-cabang")
    @JwtRequired(permissions = {"BARANG_UPDATE"})
    @Operation(summary = "Atur/aktifkan stok barang di sebuah cabang", description = "Upsert baris stok cabang untuk master ini")
    public ResponseEntity<BaseResponse<BarangStokCabangResponse>> upsertStokCabang(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpsertBarangStokCabangRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        BarangStokCabangResponse data = barangService.upsertStokCabang(id, request, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menyimpan stok cabang", data));
    }

    @DeleteMapping("/{id}/stok-cabang/{cabangId}")
    @JwtRequired(permissions = {"BARANG_UPDATE"})
    @Operation(summary = "Hapus ketersediaan barang di sebuah cabang", description = "Menghapus baris stok cabang")
    public ResponseEntity<BaseResponse<Void>> deleteStokCabang(
            @PathVariable("id") Long id,
            @PathVariable("cabangId") Long cabangId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        barangService.deleteStokCabang(id, cabangId, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Barang dihapus dari cabang", null));
    }
}