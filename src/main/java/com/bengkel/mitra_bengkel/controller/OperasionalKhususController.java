package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.operasional.CreateOperasionalKhususRequest;
import com.bengkel.mitra_bengkel.dto.operasional.OperasionalKhususResponse;
import com.bengkel.mitra_bengkel.dto.operasional.UpdateOperasionalKhususRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.OperasionalService;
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
@RequestMapping("/api/operasional-khusus")
@RequiredArgsConstructor
@Tag(name = "Operasional Khusus API", description = "API untuk mengelola libur khusus cabang")
public class OperasionalKhususController {

    private static final Logger log = LoggerFactory.getLogger(OperasionalKhususController.class);
    private final OperasionalService operasionalService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_JADWAL_LIBUR", "MENU_ANTRIAN", "MENU_BOOKING"})
    @Operation(summary = "Mengambil daftar libur khusus", description = "Endpoint untuk mengambil semua libur khusus cabang login")
    public ResponseEntity<BaseResponse<List<OperasionalKhususResponse>>> getAllOperasionalKhusus() {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        log.info("Request getAllOperasionalKhusus - cabangId: {}", cabangId);
        List<OperasionalKhususResponse> response = operasionalService.getAllOperasionalKhusus(cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data libur khusus", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"JADWAL_CREATE"})
    @Operation(summary = "Menambah libur khusus", description = "Endpoint untuk menambah tanggal libur khusus cabang")
    public ResponseEntity<BaseResponse<OperasionalKhususResponse>> createOperasionalKhusus(
            @Parameter(description = "Data libur khusus baru", required = true) @Valid @RequestBody CreateOperasionalKhususRequest request) {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        log.info("Request createOperasionalKhusus - tanggal: {}, cabangId: {}", request.getTanggal(), cabangId);
        OperasionalKhususResponse response = operasionalService.saveOperasionalKhusus(request, cabangId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah libur khusus", response));
    }

    @PostMapping("/update-operasional-khusus")
    @JwtRequired(permissions = {"JADWAL_UPDATE"})
    @Operation(summary = "Mengupdate libur khusus", description = "Endpoint untuk mengupdate libur khusus berdasarkan ID")
    public ResponseEntity<BaseResponse<OperasionalKhususResponse>> updateOperasionalKhusus(
            @Parameter(description = "Data libur khusus yang akan diupdate", required = true) @Valid @RequestBody UpdateOperasionalKhususRequest request) {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        Long id = request.getId();
        log.info("Request updateOperasionalKhusus - id: {}, cabangId: {}", id, cabangId);
        OperasionalKhususResponse response = operasionalService.updateOperasionalKhusus(id, request, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate libur khusus", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"JADWAL_DELETE"})
    @Operation(summary = "Menghapus libur khusus", description = "Endpoint untuk menghapus libur khusus berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteOperasionalKhusus(
            @Parameter(description = "ID Libur Khusus", required = true) @PathVariable("id") Long id) {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        log.info("Request deleteOperasionalKhusus - id: {}, cabangId: {}", id, cabangId);
        Boolean deleted = operasionalService.deleteOperasionalKhusus(id, cabangId);
        if (deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus libur khusus", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Libur khusus tidak ditemukan"));
        }
    }
}
