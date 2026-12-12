package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.PaymentRequest;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.PaymentSessionResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanPlatformResponse;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.UpdateTagihanPlatformRequest;
import com.bengkel.mitra_bengkel.service.TagihanPlatformService;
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
@RequestMapping("/api/tagihan-platform")
@RequiredArgsConstructor
@Tag(name = "Tagihan Platform API", description = "API untuk mengelola tagihan fee platform bengkel")
public class TagihanPlatformController {

    private static final Logger log = LoggerFactory.getLogger(TagihanPlatformController.class);
    private final TagihanPlatformService tagihanPlatformService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_TAGIHAN_PLATFORM"})
    @Operation(summary = "Mengambil semua tagihan platform dengan pagination", description = "Filter berdasarkan status, periode bulan/tahun, dan rentang tanggal")
    public ResponseEntity<BaseResponse<PaginationResponse<TagihanPlatformResponse>>> getAllTagihan(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "periodeBulan", required = false) Integer periodeBulan,
            @RequestParam(value = "periodeTahun", required = false) Integer periodeTahun,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info(
                "Request getAllTagihan - page: {}, perPage: {}, status: {}, periodeBulan: {}, periodeTahun: {}, startDate: {}, endDate: {}, perusahaanId: {}",
                page, perPage, status, periodeBulan, periodeTahun, startDate, endDate, perusahaanId);

        PaginationResponse<TagihanPlatformResponse> result = tagihanPlatformService.getAllTagihanWithPagination(
                page, perPage, status, periodeBulan, periodeTahun, startDate, endDate, perusahaanId);

        log.info("Response getAllTagihan: {} data ditemukan", result.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data tagihan platform", result));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_TAGIHAN_PLATFORM"})
    @Operation(summary = "Mengambil detail tagihan platform berdasarkan ID")
    public ResponseEntity<BaseResponse<TagihanPlatformResponse>> getTagihanById(
            @Parameter(description = "ID Tagihan Platform", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getTagihanById - id: {}, perusahaanId: {}", id, perusahaanId);
        TagihanPlatformResponse response = tagihanPlatformService.getTagihanById(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data tagihan platform", response));
    }

    @PostMapping("/update-tagihan/{id}")
    @JwtRequired(roles = {"SuperAdmin"})
    @Operation(summary = "Mengupdate status tagihan platform", description = "Mengupdate status tagihan (pending / paid / overdue) beserta referensi pembayaran")
    public ResponseEntity<BaseResponse<TagihanPlatformResponse>> updateTagihan(
            @Parameter(description = "ID Tagihan Platform", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data update tagihan", required = true) @Valid @RequestBody UpdateTagihanPlatformRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request updateTagihan - id: {}, status: {}, perusahaanId: {}", id, request.getStatus(), perusahaanId);
        TagihanPlatformResponse response = tagihanPlatformService.updateTagihan(id, request, perusahaanId);
        log.info("Response updateTagihan: Tagihan berhasil diupdate, id={}", id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate tagihan platform", response));
    }

    @PostMapping("/{id}/pay")
    @JwtRequired(permissions = {"MENU_TAGIHAN_PLATFORM"})
    @Operation(summary = "Membuat sesi pembayaran iPaymu", description = "Membuat (atau menggunakan ulang) sesi pembayaran iPaymu dan mengembalikan URL halaman pembayaran")
    public ResponseEntity<BaseResponse<PaymentSessionResponse>> payTagihan(
            @Parameter(description = "ID Tagihan Platform", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Metode pembayaran opsional (qris / va)")
            @RequestBody(required = false) PaymentRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        String paymentMethod = request != null ? request.getPaymentMethod() : null;
        log.info("Request payTagihan - id: {}, perusahaanId: {}, paymentMethod: {}", id, perusahaanId, paymentMethod);
        PaymentSessionResponse response = tagihanPlatformService.createPayment(id, perusahaanId, paymentMethod);
        return ResponseEntity.ok(BaseResponse.success("Berhasil membuat sesi pembayaran", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(roles = {"SuperAdmin"})
    @Operation(summary = "Menghapus tagihan platform", description = "Hanya tagihan dengan status selain 'paid' yang dapat dihapus")
    public ResponseEntity<BaseResponse<Void>> deleteTagihan(
            @Parameter(description = "ID Tagihan Platform", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteTagihan - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = tagihanPlatformService.deleteTagihan(id, perusahaanId);
        if (deleted) {
            log.info("Response deleteTagihan: Tagihan berhasil dihapus, id={}", id);
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus tagihan platform", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Tagihan platform tidak ditemukan"));
        }
    }
}
