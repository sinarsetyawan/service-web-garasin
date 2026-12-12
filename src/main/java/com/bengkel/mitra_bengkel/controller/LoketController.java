package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.loket.CreateLoketRequest;
import com.bengkel.mitra_bengkel.dto.loket.LoketResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.LoketService;
import com.bengkel.mitra_bengkel.util.JwtContext;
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
@RequestMapping("/api/loket")
@RequiredArgsConstructor
@Tag(name = "Loket API", description = "API untuk mengelola data loket (counter) per cabang")
public class LoketController {

    private static final Logger log = LoggerFactory.getLogger(LoketController.class);
    private final LoketService loketService;

    @GetMapping
    @JwtRequired(permissions = {"MENU_MASTER_LOKET"})
    @Operation(summary = "Mengambil semua loket dengan pagination",
               description = "Filter opsional: cabangId, status ('1'=aktif, '0'=nonaktif), search nomor/cabang.")
    public ResponseEntity<BaseResponse<PaginationResponse<LoketResponse>>> getAllLoket(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long cabangId,
            @RequestParam(required = false) String status) {
        log.info("Request getAllLoket - page: {}, limit: {}, cabangId: {}, status: {}", page, limit, cabangId, status);
        PaginationResponse<LoketResponse> result = loketService.getAllLoket(page, limit, search, cabangId, status);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data loket", result));
    }

    @GetMapping("/by-cabang/{cabangId}")
    @JwtRequired(permissions = {"MENU_ANTRIAN"})
    @Operation(summary = "Daftar loket aktif per cabang",
               description = "Mengambil loket aktif untuk dropdown saat memanggil antrian (CALLING).")
    public ResponseEntity<BaseResponse<List<LoketResponse>>> getLoketByCabang(
            @Parameter(description = "ID Cabang", required = true) @PathVariable("cabangId") Long cabangId) {
        log.info("Request getLoketByCabang - cabangId: {}", cabangId);
        List<LoketResponse> result = loketService.listAktifByCabang(cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data loket cabang", result));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_MASTER_LOKET"})
    @Operation(summary = "Mengambil loket berdasarkan ID")
    public ResponseEntity<BaseResponse<LoketResponse>> getLoketById(
            @Parameter(description = "ID Loket", required = true) @PathVariable("id") Long id) {
        LoketResponse response = loketService.getLoketById(id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data loket", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"MASTER_CREATE"})
    @Operation(summary = "Menambah loket baru")
    public ResponseEntity<BaseResponse<LoketResponse>> createLoket(
            @Parameter(description = "Data loket baru", required = true) @Valid @RequestBody CreateLoketRequest request) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request createLoket - nomorLoket: {}, cabangId: {}", request.getNomorLoket(), request.getCabangId());
        LoketResponse response = loketService.createLoket(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah loket baru", response));
    }

    @PutMapping("/{id}")
    @JwtRequired(permissions = {"MASTER_UPDATE"})
    @Operation(summary = "Mengupdate loket")
    public ResponseEntity<BaseResponse<LoketResponse>> updateLoket(
            @Parameter(description = "ID Loket", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data loket yang akan diupdate", required = true) @Valid @RequestBody CreateLoketRequest request) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request updateLoket - id: {}", id);
        LoketResponse response = loketService.updateLoket(id, request, currentUserId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate loket", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"MASTER_DELETE"})
    @Operation(summary = "Menghapus loket")
    public ResponseEntity<BaseResponse<Void>> deleteLoket(
            @Parameter(description = "ID Loket", required = true) @PathVariable("id") Long id) {
        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request deleteLoket - id: {}", id);
        Boolean deleted = loketService.deleteLoket(id, currentUserId);
        if (deleted != null && deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus loket", null));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Loket tidak ditemukan", "Data tidak ditemukan"));
    }
}
