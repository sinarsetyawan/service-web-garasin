package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.operasional.CreateOperasionalRequest;
import com.bengkel.mitra_bengkel.dto.operasional.OperasionalResponse;
import com.bengkel.mitra_bengkel.dto.operasional.UpdateOperasionalRequest;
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
@RequestMapping("/api/operasional")
@RequiredArgsConstructor
@Tag(name = "Operasional API", description = "API untuk mengelola jadwal operasional harian cabang")
public class OperasionalController {

    private static final Logger log = LoggerFactory.getLogger(OperasionalController.class);
    private final OperasionalService operasionalService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_JADWAL_OPERASIONAL", "MENU_ANTRIAN", "MENU_BOOKING"})
    @Operation(summary = "Mengambil jadwal operasional cabang", description = "Endpoint untuk mengambil semua jadwal harian cabang login")
    public ResponseEntity<BaseResponse<List<OperasionalResponse>>> getAllOperasional() {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        log.info("Request getAllOperasional - cabangId: {}", cabangId);
        List<OperasionalResponse> response = operasionalService.getAllOperasional(cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data operasional", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"JADWAL_CREATE"})
    @Operation(summary = "Menambah jadwal operasional", description = "Endpoint untuk menambah jadwal operasional cabang")
    public ResponseEntity<BaseResponse<OperasionalResponse>> createOperasional(
            @Parameter(description = "Data operasional baru", required = true) @Valid @RequestBody CreateOperasionalRequest request) {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        log.info("Request createOperasional - hari: {}, cabangId: {}", request.getHari(), cabangId);
        OperasionalResponse response = operasionalService.saveOperasional(request, cabangId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah jadwal operasional", response));
    }

    @PostMapping("/update-operasional")
    @JwtRequired(permissions = {"JADWAL_UPDATE"})
    @Operation(summary = "Mengupdate jadwal operasional", description = "Endpoint untuk mengupdate jadwal operasional berdasarkan ID")
    public ResponseEntity<BaseResponse<OperasionalResponse>> updateOperasional(
            @Parameter(description = "Data operasional yang akan diupdate", required = true) @Valid @RequestBody UpdateOperasionalRequest request) {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        Long id = request.getId();
        log.info("Request updateOperasional - id: {}, cabangId: {}", id, cabangId);
        OperasionalResponse response = operasionalService.updateOperasional(id, request, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate jadwal operasional", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"JADWAL_DELETE"})
    @Operation(summary = "Menghapus jadwal operasional", description = "Endpoint untuk menghapus jadwal operasional berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteOperasional(
            @Parameter(description = "ID Operasional", required = true) @PathVariable("id") Long id) {
        Long cabangId = tenantResolver.currentCabangId();
        if (cabangId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki cabang"));
        }

        log.info("Request deleteOperasional - id: {}, cabangId: {}", id, cabangId);
        Boolean deleted = operasionalService.deleteOperasional(id, cabangId);
        if (deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus jadwal operasional", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Jadwal operasional tidak ditemukan"));
        }
    }
}
