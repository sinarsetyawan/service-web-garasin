package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.kuota.CreateKuotaAntrianRequest;
import com.bengkel.mitra_bengkel.dto.kuota.KuotaAntrianResponse;
import com.bengkel.mitra_bengkel.dto.kuota.UpdateKuotaAntrianRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.KuotaAntrianService;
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

import java.util.List;

@RestController
@RequestMapping("/api/kuota")
@RequiredArgsConstructor
@Tag(name = "Kuota API", description = "API untuk mengelola kuota booking per cabang")
public class KuotaController {

    private static final Logger log = LoggerFactory.getLogger(KuotaController.class);
    private final KuotaAntrianService kuotaAntrianService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_KUOTA_BOOKING"})
    @Operation(summary = "Mengambil kuota",
               description = "Jika token memiliki cabangId, hanya mengembalikan kuota cabang tersebut. Jika tidak, mengembalikan semua kuota perusahaan.")
    public ResponseEntity<BaseResponse<List<KuotaAntrianResponse>>> getAllKuota() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long cabangId = tenantResolver.currentCabangId();
        log.info("Request getAllKuota - perusahaanId: {}, cabangId: {}", perusahaanId, cabangId);

        List<KuotaAntrianResponse> data;
        if (cabangId != null) {
            data = kuotaAntrianService.getKuotaForCabang(perusahaanId, cabangId)
                    .map(List::of)
                    .orElse(List.of());
        } else {
            data = kuotaAntrianService.getAllKuota(perusahaanId);
        }

        log.info("Response getAllKuota: {} kuota ditemukan", data.size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data kuota", data));
    }

    @PostMapping
    @JwtRequired(permissions = {"KUOTA_BOOKING_CREATE"})
    @Operation(summary = "Membuat kuota baru",
               description = "Membuat konfigurasi kuota online dan walk-in untuk cabang yang belum memiliki kuota.")
    public ResponseEntity<BaseResponse<KuotaAntrianResponse>> createKuota(
            @Valid @RequestBody CreateKuotaAntrianRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long userId = JwtContext.getCurrentUserId();
        Long cabangIdFromJwt = tenantResolver.currentCabangId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        // Cabang user can only create quota for their own cabang
        if (cabangIdFromJwt != null) {
            request.setCabangId(cabangIdFromJwt);
        }
        if (request.getCabangId() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(BaseResponse.error("Bad Request", "cabangId wajib diisi"));
        }
        log.info("Request createKuota - cabangId: {}, perusahaanId: {}", request.getCabangId(), perusahaanId);
        KuotaAntrianResponse response = kuotaAntrianService.saveKuota(request, perusahaanId, userId);
        log.info("Response createKuota: Kuota ID {} berhasil dibuat", response.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil membuat kuota", response));
    }

    @PostMapping("/update-kuota")
    @JwtRequired(permissions = {"KUOTA_BOOKING_UPDATE"})
    @Operation(summary = "Mengupdate kuota",
               description = "Mengupdate konfigurasi kuota online dan walk-in. Cabang hanya dapat mengupdate kuota miliknya sendiri.")
    public ResponseEntity<BaseResponse<KuotaAntrianResponse>> updateKuota(
            @Parameter(description = "Data kuota yang akan diupdate", required = true)
            @Valid @RequestBody UpdateKuotaAntrianRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();
        Long userId = JwtContext.getCurrentUserId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        log.info("Request updateKuota - id: {}, perusahaanId: {}, cabangId: {}", request.getId(), perusahaanId, cabangId);
        KuotaAntrianResponse response = kuotaAntrianService.updateKuota(request.getId(), request, perusahaanId, cabangId, userId);
        log.info("Response updateKuota: Kuota ID {} berhasil diupdate", request.getId());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate kuota", response));
    }
}
