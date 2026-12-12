package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.pembelian.BatalCicilanRequest;
import com.bengkel.mitra_bengkel.dto.pembelian.BatalPembelianRequest;
import com.bengkel.mitra_bengkel.dto.pembelian.CreatePembelianRequest;
import com.bengkel.mitra_bengkel.dto.pembelian.PembelianResponse;
import com.bengkel.mitra_bengkel.dto.pembelian.TambahCicilanRequest;
import com.bengkel.mitra_bengkel.dto.pembelian.UpdatePembelianRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.PembelianService;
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
@RequestMapping("/api/pembelian")
@RequiredArgsConstructor
@Tag(name = "Pembelian API", description = "API untuk mengelola data pembelian barang bengkel")
public class PembelianController {

    private static final Logger log = LoggerFactory.getLogger(PembelianController.class);
    private final PembelianService pembelianService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_TRANSAKSI_PEMBELIAN"})
    @Operation(summary = "Mengambil semua data pembelian dengan pagination", description = "Endpoint untuk mengambil semua data pembelian dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<PembelianResponse>>> getAllPembelian(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info(
                "Request getAllPembelian - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}, cabangId: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
        PaginationResponse<PembelianResponse> paginationResponse = pembelianService
                .getAllPembelianWithPagination(page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
        log.info("Response getAllPembelian: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data pembelian", paginationResponse));
    }

    @PostMapping
    @JwtRequired(permissions = {"TRANSAKSI_CREATE"})
    @Operation(summary = "Menambah pembelian baru", description = "Endpoint untuk membuat pembelian baru ke database")
    public ResponseEntity<BaseResponse<PembelianResponse>> createPembelian(
            @Parameter(description = "Data pembelian baru", required = true) @Valid @RequestBody CreatePembelianRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createPembelian payload: {}", request);
        PembelianResponse response = pembelianService.savePembelian(request, perusahaanId, cabangId);

        log.info("Response createPembelian: Pembelian berhasil dibuat");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah pembelian baru", response));
    }

    @PostMapping("/update-pembelian")
    @JwtRequired(permissions = {"TRANSAKSI_UPDATE"})
    @Operation(summary = "Mengupdate pembelian", description = "Endpoint untuk mengupdate data pembelian berdasarkan ID")
    public ResponseEntity<BaseResponse<PembelianResponse>> updatePembelian(
            @Parameter(description = "Data pembelian yang akan diupdate", required = true) @Valid @RequestBody UpdatePembelianRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updatePembelian - id: {}, payload: {}", id, request);
        PembelianResponse response = pembelianService.updatePembelian(id, request, perusahaanId, cabangId);

        log.info("Response updatePembelian: Pembelian berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate pembelian", response));
    }

    @PostMapping("/{id}/cicilan")
    @JwtRequired(permissions = {"TRANSAKSI_UPDATE"})
    @Operation(summary = "Menambah angsuran pembelian", description = "Endpoint untuk menambah satu angsuran (cicilan) pada pembelian hutang supplier")
    public ResponseEntity<BaseResponse<PembelianResponse>> tambahCicilan(
            @Parameter(description = "ID pembelian", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data angsuran baru", required = true) @Valid @RequestBody TambahCicilanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request tambahCicilan - pembelianId: {}, payload: {}", id, request);
        PembelianResponse response = pembelianService.tambahCicilan(id, request, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menambah angsuran", response));
    }

    @PostMapping("/{id}/cicilan/{cicilanId}/batal")
    @JwtRequired(permissions = {"SUPPLIER_HUTANG_CANCEL"})
    @Operation(summary = "Membatalkan angsuran pembelian", description = "Endpoint untuk membatalkan (soft-cancel) satu angsuran cicilan pembelian dengan alasan; angsuran tetap tersimpan sebagai riwayat")
    public ResponseEntity<BaseResponse<PembelianResponse>> batalCicilan(
            @Parameter(description = "ID pembelian", required = true) @PathVariable("id") Long id,
            @Parameter(description = "ID angsuran", required = true) @PathVariable("cicilanId") Long cicilanId,
            @Parameter(description = "Alasan pembatalan", required = true) @Valid @RequestBody BatalCicilanRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request batalCicilan - pembelianId: {}, cicilanId: {}", id, cicilanId);
        PembelianResponse response = pembelianService.batalCicilan(id, cicilanId, request.getAlasan(), perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil membatalkan angsuran", response));
    }

    @PostMapping("/{id}/batal")
    @JwtRequired(permissions = {"TRANSAKSI_DELETE"})
    @Operation(summary = "Membatalkan pembelian tempo", description = "Endpoint untuk membatalkan (soft-cancel) pembelian tempo: stok dibalik, angsuran di-CANCELLED, hutang dinolkan, status menjadi 'batal' dengan jejak audit")
    public ResponseEntity<BaseResponse<PembelianResponse>> batalPembelian(
            @Parameter(description = "ID pembelian", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Alasan pembatalan", required = true) @Valid @RequestBody BatalPembelianRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request batalPembelian - pembelianId: {}", id);
        PembelianResponse response = pembelianService.batalPembelian(id, request.getAlasan(), perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil membatalkan pembelian", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"TRANSAKSI_DELETE"})
    @Operation(summary = "Menghapus pembelian", description = "Endpoint untuk menghapus pembelian berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deletePembelian(
            @Parameter(description = "ID pembelian", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deletePembelian - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = pembelianService.deletePembelian(id, perusahaanId, cabangId);
        if (deleted) {
            log.info("Response deletePembelian: berhasil menghapus pembelian");
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus pembelian", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Pembelian tidak ditemukan"));
        }
    }
}
