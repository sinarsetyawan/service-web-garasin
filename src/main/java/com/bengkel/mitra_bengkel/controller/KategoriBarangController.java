package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kategori_barang.BulkCreateKategoriBarangRequest;
import com.bengkel.mitra_bengkel.dto.kategori_barang.CreateKategoriBarangRequest;
import com.bengkel.mitra_bengkel.dto.kategori_barang.ImportKategoriBarangResponse;
import com.bengkel.mitra_bengkel.dto.kategori_barang.KategoriBarangResponse;
import com.bengkel.mitra_bengkel.dto.kategori_barang.UpdateKategoriBarangRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.KategoriBarangImportService;
import com.bengkel.mitra_bengkel.service.KategoriBarangService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/kategori-barang")
@RequiredArgsConstructor
@Tag(name = "Kategori Barang API", description = "API untuk mengelola data kategori barang")
public class KategoriBarangController {

    private static final Logger log = LoggerFactory.getLogger(KategoriBarangController.class);
    private final KategoriBarangService kategoriBarangService;
    private final KategoriBarangImportService kategoriBarangImportService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_MASTER_KATEGORI", "MENU_BARANG_DATA"})
    @Operation(summary = "Mengambil semua data kategori barang dengan pagination", description = "Endpoint untuk mengambil semua data kategori barang dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<KategoriBarangResponse>>> getAllKategoriBarang(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        PaginationResponse<KategoriBarangResponse> paginationResponse = kategoriBarangService
                .getAllKategoriBarangWithPagination(
                        page, perPage, search, status, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data kategori barang", paginationResponse));
    }

    @PostMapping
    @JwtRequired(permissions = {"MASTER_CREATE"})
    @Operation(summary = "Menambah kategori barang baru", description = "Endpoint untuk menambah kategori barang ke database")
    public ResponseEntity<BaseResponse<KategoriBarangResponse>> createKategoriBarang(
            @Parameter(description = "Data kategori baru", required = true) @Valid @RequestBody CreateKategoriBarangRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        KategoriBarangResponse response = kategoriBarangService.saveKategoriBarang(request, perusahaanId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah kategori barang baru", response));
    }

    @PostMapping("/update-kategori")
    @JwtRequired(permissions = {"MASTER_UPDATE"})
    @Operation(summary = "Mengupdate kategori barang", description = "Endpoint untuk mengupdate data kategori barang berdasarkan ID")
    public ResponseEntity<BaseResponse<KategoriBarangResponse>> updateKategoriBarang(
            @Parameter(description = "Data kategori yang akan diupdate", required = true) @Valid @RequestBody UpdateKategoriBarangRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        KategoriBarangResponse response = kategoriBarangService.updateKategoriBarang(id, request, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate kategori barang", response));
    }

    /**
     * Impor massal kategori barang.
     *
     * <p>
     * <b>Selalu membalas HTTP 200</b>, bahkan bila semua baris gagal. Kegagalan
     * sebagian adalah hasil normal sebuah impor, bukan error transport — dan api
     * client di frontend membuang response body pada status non-2xx, sehingga status
     * selain 200 akan menghancurkan laporan per baris. Jangan diubah ke 207/400.
     *
     * <p>
     * Satu request bulk hanya memakan satu token rate-limit tulis (lihat
     * {@code JwtInterceptor}), sedangkan memanggil {@code POST /api/kategori-barang}
     * berulang akan kena 429 pada baris ke-101 di tiap jendela 60 detik.
     */
    @PostMapping("/bulk")
    @JwtRequired(permissions = {"MASTER_CREATE"})
    @Operation(summary = "Impor banyak kategori barang sekaligus", description = "Menyimpan banyak kategori barang dalam satu request. Setiap baris diproses dalam transaksi terpisah sehingga baris yang gagal tidak membatalkan baris lain. Selalu mengembalikan 200 dengan laporan per baris.")
    public ResponseEntity<BaseResponse<ImportKategoriBarangResponse>> bulkCreateKategoriBarang(
            @Parameter(description = "Daftar kategori barang yang akan diimpor", required = true) @Valid @RequestBody BulkCreateKategoriBarangRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request bulkCreateKategoriBarang - {} baris, perusahaanId: {}", request.getItems().size(),
                perusahaanId);
        ImportKategoriBarangResponse result = kategoriBarangImportService.importKategoriBarang(request.getItems(),
                perusahaanId);
        log.info("Response bulkCreateKategoriBarang: {} berhasil, {} gagal", result.getSuccessCount(),
                result.getFailedCount());

        return ResponseEntity.ok(BaseResponse.success(
                String.format("Impor selesai: %d berhasil, %d gagal", result.getSuccessCount(),
                        result.getFailedCount()),
                result));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"MASTER_DELETE"})
    @Operation(summary = "Menghapus kategori barang", description = "Endpoint untuk menghapus kategori barang")
    public ResponseEntity<BaseResponse<Void>> deleteKategoriBarang(
            @Parameter(description = "ID Kategori", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Boolean deleted = kategoriBarangService.deleteKategoriBarang(id, perusahaanId);
        if (deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus kategori barang", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Kategori barang tidak ditemukan"));
        }
    }
}
