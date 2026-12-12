package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.service.SupplierImportService;
import com.bengkel.mitra_bengkel.service.SupplierService;
import com.bengkel.mitra_bengkel.dto.supplier.BulkCreateSupplierRequest;
import com.bengkel.mitra_bengkel.dto.supplier.CreateSupplierRequest;
import com.bengkel.mitra_bengkel.dto.supplier.ImportSupplierResponse;
import com.bengkel.mitra_bengkel.dto.supplier.SupplierResponse;
import com.bengkel.mitra_bengkel.dto.supplier.UpdateSupplierRequest;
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

@RestController
@RequestMapping("/api/supplier")
@RequiredArgsConstructor
@Tag(name = "Supplier API", description = "API untuk mengelola data supplier bengkel")
public class SupplierController {

    private static final Logger log = LoggerFactory.getLogger(SupplierController.class);
    private final SupplierService supplierService;
    private final SupplierImportService supplierImportService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_SUPPLIER", "MENU_TRANSAKSI_PEMBELIAN"})
    @Operation(summary = "Mengambil semua data supplier dengan pagination", description = "Endpoint untuk mengambil semua data supplier dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<SupplierResponse>>> getAllSupplier(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (status != null && status.trim().isEmpty()) {
            status = null;
        }

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getAllSupplier - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId);
        PaginationResponse<SupplierResponse> paginationResponse = supplierService.getAllSupplierWithPagination(
                page, perPage, search, status, perusahaanId, startDate, endDate);
        log.info("Response getAllSupplier: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data supplier", paginationResponse));
    }

    @PostMapping
    @JwtRequired(permissions = {"SUPPLIER_CREATE"})
    @Operation(summary = "Menambah supplier baru", description = "Endpoint untuk menambah supplier baru ke database")
    public ResponseEntity<BaseResponse<SupplierResponse>> createSupplier(
            @Parameter(description = "Data supplier baru", required = true) @Valid @RequestBody CreateSupplierRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long cabangId = tenantResolver.currentCabangId();

        log.info("Request createSupplier payload: {}", request);
        SupplierResponse savedSupplier = supplierService.saveSupplier(request, perusahaanId, cabangId);
        log.info("Response createSupplier: Supplier berhasil dibuat dengan ID {}", savedSupplier.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah supplier baru", savedSupplier));
    }

    /**
     * Impor massal supplier.
     *
     * <p>
     * <b>Selalu membalas HTTP 200</b>, bahkan bila semua baris gagal. Kegagalan
     * sebagian adalah hasil normal sebuah impor, bukan error transport — dan api
     * client di frontend membuang response body pada status non-2xx, sehingga status
     * selain 200 akan menghancurkan laporan per baris. Jangan diubah ke 207/400.
     *
     * <p>
     * Satu request bulk hanya memakan satu token rate-limit tulis (lihat
     * {@code JwtInterceptor}), sedangkan memanggil {@code POST /api/supplier} berulang
     * akan kena 429 pada baris ke-101 di tiap jendela 60 detik.
     */
    @PostMapping("/bulk")
    @JwtRequired(permissions = {"SUPPLIER_CREATE"})
    @Operation(summary = "Impor banyak supplier sekaligus", description = "Menyimpan banyak supplier dalam satu request. Setiap baris diproses dalam transaksi terpisah sehingga baris yang gagal tidak membatalkan baris lain. Selalu mengembalikan 200 dengan laporan per baris.")
    public ResponseEntity<BaseResponse<ImportSupplierResponse>> bulkCreateSupplier(
            @Parameter(description = "Daftar supplier yang akan diimpor", required = true) @Valid @RequestBody BulkCreateSupplierRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        Long cabangId = tenantResolver.currentCabangId();

        log.info("Request bulkCreateSupplier - {} baris, perusahaanId: {}, cabangId: {}",
                request.getItems().size(), perusahaanId, cabangId);
        ImportSupplierResponse result = supplierImportService.importSupplier(request.getItems(), perusahaanId,
                cabangId);
        log.info("Response bulkCreateSupplier: {} berhasil, {} gagal", result.getSuccessCount(),
                result.getFailedCount());

        return ResponseEntity.ok(BaseResponse.success(
                String.format("Impor selesai: %d berhasil, %d gagal", result.getSuccessCount(),
                        result.getFailedCount()),
                result));
    }

    @PostMapping("/update-supplier")
    @JwtRequired(permissions = {"SUPPLIER_UPDATE"})
    @Operation(summary = "Mengupdate supplier", description = "Endpoint untuk mengupdate data supplier berdasarkan ID")
    public ResponseEntity<BaseResponse<SupplierResponse>> updateSupplier(
            @Parameter(description = "Data supplier yang akan diupdate", required = true) @Valid @RequestBody UpdateSupplierRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updateSupplier - id: {}, payload: {}", id, request);
        SupplierResponse updatedSupplier = supplierService.updateSupplier(id, request, perusahaanId);
        log.info("Response updateSupplier: Supplier berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate supplier", updatedSupplier));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"SUPPLIER_DELETE"})
    @Operation(summary = "Menghapus supplier", description = "Endpoint untuk menghapus supplier (soft-delete jika sudah ada transaksi)")
    public ResponseEntity<BaseResponse<Void>> deleteSupplier(
            @Parameter(description = "ID Supplier", required = true) @PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteSupplier - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = supplierService.deleteSupplier(id, perusahaanId);
        if (deleted) {
            log.info("Response deleteSupplier: berhasil menghapus supplier");
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus supplier", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Supplier tidak ditemukan"));
        }
    }
}
