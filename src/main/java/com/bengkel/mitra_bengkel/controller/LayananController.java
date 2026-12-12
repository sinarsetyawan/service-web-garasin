package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.layanan.BulkCreateLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.CreateLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.ImportLayananResponse;
import com.bengkel.mitra_bengkel.dto.layanan.LayananCabangResponse;
import com.bengkel.mitra_bengkel.dto.layanan.LayananResponse;
import com.bengkel.mitra_bengkel.dto.layanan.UpdateLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.UpdateMasterLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.UpsertLayananCabangRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.LayananImportService;
import com.bengkel.mitra_bengkel.service.LayananService;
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

import java.util.List;

@RestController
@RequestMapping("/api/layanan")
@RequiredArgsConstructor
@Tag(name = "Layanan API", description = "API untuk mengelola data layanan/jasa bengkel")
public class LayananController {

    private static final Logger log = LoggerFactory.getLogger(LayananController.class);
    private final LayananService layananService;
    private final LayananImportService layananImportService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_LAYANAN", "TRANSAKSI_CREATE"})
    @Operation(summary = "Mengambil layanan cabang aktif dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<LayananResponse>>> getAllLayanan(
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

        PaginationResponse<LayananResponse> paginationResponse = layananService.getAllLayananWithPagination(
                page, perPage, search, status, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data layanan", paginationResponse));
    }

    @GetMapping("/master")
    @JwtRequired(permissions = {"MENU_MASTER_LAYANAN", "MENU_LAYANAN"})
    @Operation(summary = "Mengambil semua master layanan (lintas cabang)")
    public ResponseEntity<BaseResponse<PaginationResponse<LayananResponse>>> getAllMasterLayanan(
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

        PaginationResponse<LayananResponse> paginationResponse = layananService.getAllMasterLayananWithPagination(
                page, perPage, search, status, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil master layanan", paginationResponse));
    }

    @PostMapping
    @JwtRequired(permissions = {"LAYANAN_CREATE"})
    @Operation(summary = "Menambah layanan baru")
    public ResponseEntity<BaseResponse<LayananResponse>> createLayanan(
            @Parameter(description = "Data layanan baru", required = true) @Valid @RequestBody CreateLayananRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        LayananResponse response = layananService.saveLayanan(request, perusahaanId, cabangId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah layanan baru", response));
    }

    /**
     * Impor massal layanan.
     *
     * <p>
     * <b>Selalu membalas HTTP 200</b>, bahkan bila semua baris gagal. Kegagalan
     * sebagian adalah hasil normal sebuah impor, bukan error transport — dan api
     * client di frontend membuang response body pada status non-2xx, sehingga status
     * selain 200 akan menghancurkan laporan per baris. Jangan diubah ke 207/400.
     *
     * <p>
     * Satu request bulk hanya memakan satu token rate-limit tulis (lihat
     * {@code JwtInterceptor}), sedangkan memanggil {@code POST /api/layanan} berulang
     * akan kena 429 pada baris ke-101 di tiap jendela 60 detik.
     */
    @PostMapping("/bulk")
    @JwtRequired(permissions = {"LAYANAN_CREATE"})
    @Operation(summary = "Impor banyak layanan sekaligus", description = "Menyimpan banyak layanan dalam satu request. Setiap baris diproses dalam transaksi terpisah sehingga baris yang gagal tidak membatalkan baris lain. Selalu mengembalikan 200 dengan laporan per baris.")
    public ResponseEntity<BaseResponse<ImportLayananResponse>> bulkCreateLayanan(
            @Parameter(description = "Daftar layanan yang akan diimpor", required = true) @Valid @RequestBody BulkCreateLayananRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        Long cabangId = tenantResolver.currentCabangId();

        log.info("Request bulkCreateLayanan - {} baris, perusahaanId: {}, cabangId: {}",
                request.getItems().size(), perusahaanId, cabangId);
        ImportLayananResponse result = layananImportService.importLayanan(request.getItems(), perusahaanId,
                cabangId);
        log.info("Response bulkCreateLayanan: {} berhasil, {} gagal", result.getSuccessCount(),
                result.getFailedCount());

        return ResponseEntity.ok(BaseResponse.success(
                String.format("Impor selesai: %d berhasil, %d gagal", result.getSuccessCount(),
                        result.getFailedCount()),
                result));
    }

    @PostMapping("/promote/{transaksiLayananId}")
    @JwtRequired(permissions = {"LAYANAN_CREATE"})
    @Operation(summary = "Jadikan layanan manual sebagai master")
    public ResponseEntity<BaseResponse<LayananResponse>> promoteLayanan(
            @Parameter(description = "ID transaksi_layanan", required = true) @PathVariable("transaksiLayananId") Long transaksiLayananId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        LayananResponse response = layananService.promoteFromTransaksiLayanan(transaksiLayananId, perusahaanId,
                cabangId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menjadikan layanan sebagai master", response));
    }

    @PostMapping("/update-layanan")
    @JwtRequired(permissions = {"LAYANAN_UPDATE"})
    @Operation(summary = "Mengupdate layanan (master + override cabang aktif)")
    public ResponseEntity<BaseResponse<LayananResponse>> updateLayanan(
            @Parameter(description = "Data layanan yang akan diupdate", required = true) @Valid @RequestBody UpdateLayananRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        LayananResponse response = layananService.updateLayanan(request.getId(), request, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate layanan", response));
    }

    @PostMapping("/master/update")
    @JwtRequired(permissions = {"LAYANAN_UPDATE"})
    @Operation(summary = "Update master layanan (tanpa mengubah override cabang)")
    public ResponseEntity<BaseResponse<LayananResponse>> updateMasterLayanan(
            @Valid @RequestBody UpdateMasterLayananRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        LayananResponse response = layananService.updateMasterLayanan(request.getId(), request, perusahaanId,
                cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate master layanan", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"LAYANAN_DELETE"})
    @Operation(summary = "Nonaktifkan layanan di cabang aktif")
    public ResponseEntity<BaseResponse<Void>> deleteLayanan(
            @Parameter(description = "ID Layanan", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        layananService.deleteLayanan(id, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Layanan dinonaktifkan di cabang ini", null));
    }

    @PostMapping("/{id}/aktifkan")
    @JwtRequired(permissions = {"LAYANAN_UPDATE"})
    @Operation(summary = "Aktifkan kembali layanan di cabang ini")
    public ResponseEntity<BaseResponse<LayananResponse>> aktifkanLayanan(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        var layanan = layananService.activateLayananInCabang(id, perusahaanId, cabangId);
        LayananResponse response = layananService.buildResponse(layanan, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Layanan diaktifkan di cabang ini", response));
    }

    @GetMapping("/{id}/layanan-cabang")
    @JwtRequired(permissions = {"LAYANAN_UPDATE", "MENU_MASTER_LAYANAN"})
    @Operation(summary = "Daftar override layanan per cabang")
    public ResponseEntity<BaseResponse<List<LayananCabangResponse>>> getLayananCabang(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        List<LayananCabangResponse> data = layananService.getLayananPerCabang(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil layanan per cabang", data));
    }

    @PostMapping("/{id}/layanan-cabang")
    @JwtRequired(permissions = {"LAYANAN_UPDATE", "MENU_MASTER_LAYANAN"})
    @Operation(summary = "Atur/aktifkan layanan di sebuah cabang")
    public ResponseEntity<BaseResponse<LayananCabangResponse>> upsertLayananCabang(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpsertLayananCabangRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        LayananCabangResponse response = layananService.upsertLayananCabang(id, request, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menyimpan layanan cabang", response));
    }

    @DeleteMapping("/{id}/layanan-cabang/{cabangId}")
    @JwtRequired(permissions = {"LAYANAN_UPDATE", "MENU_MASTER_LAYANAN"})
    @Operation(summary = "Nonaktifkan layanan di cabang tertentu")
    public ResponseEntity<BaseResponse<Void>> deleteLayananCabang(
            @PathVariable("id") Long id,
            @PathVariable("cabangId") Long cabangId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        layananService.deleteLayananCabang(id, cabangId, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Layanan dinonaktifkan di cabang", null));
    }
}
