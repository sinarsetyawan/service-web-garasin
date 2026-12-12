package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.DaftarKendaraanResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.BulkCreateDaftarKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.CreateDaftarKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.ImportDaftarKendaraanResponse;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.UpdateDaftarKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.DaftarKendaraanImportService;
import com.bengkel.mitra_bengkel.service.DaftarKendaraanService;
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
@RequestMapping("/api/daftar-kendaraan")
@RequiredArgsConstructor
@Tag(name = "Daftar Kendaraan API", description = "API untuk mengelola daftar master kendaraan per perusahaan")
public class DaftarKendaraanController {

    private final DaftarKendaraanService daftarKendaraanService;
    private final DaftarKendaraanImportService daftarKendaraanImportService;
    private final TenantResolver tenantResolver;
    private static final Logger log = LoggerFactory.getLogger(DaftarKendaraanController.class);

    @GetMapping
    @JwtRequired(permissions = {"MENU_MASTER_KENDARAAN", "MENU_PELANGGAN"})
    @Operation(summary = "Mengambil daftar master kendaraan dengan pagination", description = "Endpoint untuk mengambil daftar master kendaraan berdasarkan perusahaan user dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<DaftarKendaraanResponse>>> getDaftarKendaraan(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getDaftarKendaraan - page: {}, perPage: {}, search: {}, status: {}, perusahaanId: {}",
                page, perPage, search, status, perusahaanId);
        PaginationResponse<DaftarKendaraanResponse> paginationResponse =
                daftarKendaraanService.getAllDaftarKendaraanWithPagination(page, perPage, search, status, perusahaanId);
        log.info("Response getDaftarKendaraan: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data daftar kendaraan", paginationResponse));
    }

    @PostMapping
    @JwtRequired(permissions = {"MASTER_CREATE"})
    @Operation(summary = "Menambah daftar kendaraan baru", description = "Endpoint untuk menambah daftar kendaraan baru ke database")
    public ResponseEntity<BaseResponse<DaftarKendaraanResponse>> createDaftarKendaraan(
            @Parameter(description = "Data kendaraan baru", required = true) @Valid @RequestBody CreateDaftarKendaraanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createDaftarKendaraan payload: {}", request);
        DaftarKendaraanResponse response = daftarKendaraanService.saveDaftarKendaraan(request, perusahaanId);
        log.info("Response createDaftarKendaraan: Kendaraan berhasil ditambahkan");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah daftar kendaraan baru", response));
    }

    @PostMapping("/update-kendaraan")
    @JwtRequired(permissions = {"MASTER_UPDATE"})
    @Operation(summary = "Mengupdate daftar kendaraan", description = "Endpoint untuk mengupdate data daftar kendaraan berdasarkan ID")
    public ResponseEntity<BaseResponse<DaftarKendaraanResponse>> updateDaftarKendaraan(
            @Parameter(description = "Data kendaraan yang akan diupdate", required = true) @Valid @RequestBody UpdateDaftarKendaraanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updateDaftarKendaraan - id: {}, payload: {}", id, request);
        DaftarKendaraanResponse response = daftarKendaraanService.updateDaftarKendaraan(id, request, perusahaanId);
        log.info("Response updateDaftarKendaraan: Kendaraan berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate daftar kendaraan", response));
    }

    /**
     * Impor massal daftar kendaraan.
     *
     * <p>
     * <b>Selalu membalas HTTP 200</b>, bahkan bila semua baris gagal. Kegagalan
     * sebagian adalah hasil normal sebuah impor, bukan error transport — dan api
     * client di frontend membuang response body pada status non-2xx, sehingga status
     * selain 200 akan menghancurkan laporan per baris. Jangan diubah ke 207/400.
     *
     * <p>
     * Satu request bulk hanya memakan satu token rate-limit tulis (lihat
     * {@code JwtInterceptor}), sedangkan memanggil {@code POST /api/daftar-kendaraan}
     * berulang akan kena 429 pada baris ke-101 di tiap jendela 60 detik.
     */
    @PostMapping("/bulk")
    @JwtRequired(permissions = {"MASTER_CREATE"})
    @Operation(summary = "Impor banyak kendaraan sekaligus", description = "Menyimpan banyak kendaraan dalam satu request. Setiap baris diproses dalam transaksi terpisah sehingga baris yang gagal tidak membatalkan baris lain. Selalu mengembalikan 200 dengan laporan per baris.")
    public ResponseEntity<BaseResponse<ImportDaftarKendaraanResponse>> bulkCreateDaftarKendaraan(
            @Parameter(description = "Daftar kendaraan yang akan diimpor", required = true) @Valid @RequestBody BulkCreateDaftarKendaraanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request bulkCreateDaftarKendaraan - {} baris, perusahaanId: {}", request.getItems().size(),
                perusahaanId);
        ImportDaftarKendaraanResponse result = daftarKendaraanImportService.importDaftarKendaraan(
                request.getItems(), perusahaanId);
        log.info("Response bulkCreateDaftarKendaraan: {} berhasil, {} gagal", result.getSuccessCount(),
                result.getFailedCount());

        return ResponseEntity.ok(BaseResponse.success(
                String.format("Impor selesai: %d berhasil, %d gagal", result.getSuccessCount(),
                        result.getFailedCount()),
                result));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"MASTER_DELETE"})
    @Operation(summary = "Menghapus daftar kendaraan", description = "Endpoint untuk menghapus daftar kendaraan")
    public ResponseEntity<BaseResponse<Void>> deleteDaftarKendaraan(
            @Parameter(description = "ID Kendaraan", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteDaftarKendaraan - id: {}, perusahaanId: {}", id, perusahaanId);
        String message = daftarKendaraanService.deleteDaftarKendaraan(id, perusahaanId);
        log.info("Response deleteDaftarKendaraan: {}", message);
        return ResponseEntity.ok(BaseResponse.success(message, null));
    }
}
