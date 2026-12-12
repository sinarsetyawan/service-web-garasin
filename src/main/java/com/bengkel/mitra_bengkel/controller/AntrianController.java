package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.antrian.AntrianResponse;
import com.bengkel.mitra_bengkel.dto.antrian.CreateAntrianRequest;
import com.bengkel.mitra_bengkel.dto.antrian.QueueInfoResponse;
import com.bengkel.mitra_bengkel.dto.antrian.UpdateAntrianRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.AntrianService;
import com.bengkel.mitra_bengkel.util.JwtContext;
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
@RequestMapping("/api/antrian")
@RequiredArgsConstructor
@Tag(name = "Antrian API", description = "API untuk mengelola data antrian pelanggan bengkel")
public class AntrianController {

    private static final Logger log = LoggerFactory.getLogger(AntrianController.class);
    private final AntrianService antrianService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_ANTRIAN"})
    @Operation(summary = "Mengambil semua data antrian dengan pagination",
               description = "Endpoint untuk mengambil semua data antrian dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<AntrianResponse>>> getAllAntrian(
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

        log.info("Request getAllAntrian - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId);
        PaginationResponse<AntrianResponse> paginationResponse = antrianService.getAllAntrianWithPagination(
                page, perPage, search, status, startDate, endDate, perusahaanId, cabangId);
        log.info("Response getAllAntrian: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data antrian", paginationResponse));
    }

    @PostMapping
    @JwtRequired(permissions = {"ANTRIAN_CREATE"})
    @Operation(summary = "Menambah antrian baru",
               description = "Endpoint untuk menambah antrian baru. Nomor antrian di-generate otomatis per hari.")
    public ResponseEntity<BaseResponse<AntrianResponse>> createAntrian(
            @Parameter(description = "Data antrian baru", required = true) @Valid @RequestBody CreateAntrianRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        Long userId = JwtContext.getCurrentUserId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createAntrian - pelangganId: {}, perusahaanId: {}", request.getPelangganId(), perusahaanId);
        AntrianResponse response = antrianService.saveAntrian(request, perusahaanId, cabangId, userId);
        log.info("Response createAntrian: Antrian berhasil dibuat, nomorAntrian: {}", response.getNomorAntrian());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah antrian baru", response));
    }

    @PostMapping("/update-antrian")
    @JwtRequired(permissions = {"ANTRIAN_UPDATE"})
    @Operation(summary = "Mengupdate antrian",
               description = "Endpoint untuk mengupdate data antrian berdasarkan ID")
    public ResponseEntity<BaseResponse<AntrianResponse>> updateAntrian(
            @Parameter(description = "Data antrian yang akan diupdate", required = true) @Valid @RequestBody UpdateAntrianRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long userId = JwtContext.getCurrentUserId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updateAntrian - id: {}, payload: {}", id, request);
        AntrianResponse response = antrianService.updateAntrian(id, request, perusahaanId, userId);
        log.info("Response updateAntrian: Antrian berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate antrian", response));
    }

    @PostMapping("/{id}/recall")
    @JwtRequired(permissions = {"ANTRIAN_UPDATE"})
    @Operation(summary = "Panggil ulang antrian",
               description = "Endpoint untuk memanggil ulang antrian yang sedang dilayani. Re-broadcast event ke layar display agar nomor diumumkan ulang.")
    public ResponseEntity<BaseResponse<AntrianResponse>> recallAntrian(
            @Parameter(description = "ID Antrian", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request recallAntrian - id: {}, perusahaanId: {}", id, perusahaanId);
        AntrianResponse response = antrianService.recallAntrian(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil memanggil ulang antrian", response));
    }

    @GetMapping("/{id}/queue-info")
    @JwtRequired(permissions = {"MENU_ANTRIAN"})
    @Operation(summary = "Cek posisi antrian",
               description = "Cek posisi antrian: nomor saat ini, antrian yang sedang dilayani, dan berapa banyak yang menunggu di depan")
    public ResponseEntity<BaseResponse<QueueInfoResponse>> getQueueInfo(
            @Parameter(description = "ID Antrian", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getQueueInfo - antrianId: {}, perusahaanId: {}", id, perusahaanId);
        QueueInfoResponse info = antrianService.getQueueInfo(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil info antrian", info));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"ANTRIAN_DELETE"})
    @Operation(summary = "Menghapus antrian",
               description = "Endpoint untuk menghapus antrian berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteAntrian(
            @Parameter(description = "ID Antrian", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteAntrian - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = antrianService.deleteAntrian(id, perusahaanId);
        if (deleted) {
            log.info("Response deleteAntrian: berhasil menghapus antrian");
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus antrian", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Antrian tidak ditemukan"));
        }
    }
}
