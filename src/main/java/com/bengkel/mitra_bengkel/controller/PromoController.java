package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.promo.ApplyPromoByKodeRequest;
import com.bengkel.mitra_bengkel.dto.promo.CreatePromoRequest;
import com.bengkel.mitra_bengkel.dto.promo.EvaluasiPromoRequest;
import com.bengkel.mitra_bengkel.dto.promo.PromoResponse;
import com.bengkel.mitra_bengkel.dto.promo.PromoValidResponse;
import com.bengkel.mitra_bengkel.dto.promo.PublishPromoRequest;
import com.bengkel.mitra_bengkel.dto.promo.UpdatePromoRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.PromoService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/promo")
@RequiredArgsConstructor
@Tag(name = "Promo API", description = "API untuk mengelola promo, voucher, dan diskon")
public class PromoController {

    private final PromoService promoService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_PROMO", "TRANSAKSI_CREATE"})
    @Operation(summary = "Daftar promo (pagination)")
    public ResponseEntity<BaseResponse<PaginationResponse<PromoResponse>>> getAll(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        PaginationResponse<PromoResponse> data =
                promoService.getAllWithPagination(page, perPage, search, status, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data promo", data));
    }

    @GetMapping("/{id}")
    @JwtRequired(permissions = {"MENU_PROMO", "TRANSAKSI_CREATE"})
    @Operation(summary = "Detail promo")
    public ResponseEntity<BaseResponse<PromoResponse>> getById(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil detail promo",
                promoService.getById(id, perusahaanId)));
    }

    @PostMapping
    @JwtRequired(permissions = {"PROMO_CREATE"})
    @Operation(summary = "Membuat promo baru")
    public ResponseEntity<BaseResponse<PromoResponse>> create(@Valid @RequestBody CreatePromoRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        PromoResponse response = promoService.create(request, perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil membuat promo", response));
    }

    @PostMapping("/update-promo")
    @JwtRequired(permissions = {"PROMO_UPDATE"})
    @Operation(summary = "Mengubah promo")
    public ResponseEntity<BaseResponse<PromoResponse>> update(@Valid @RequestBody UpdatePromoRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        PromoResponse response = promoService.update(request.getId(), request, perusahaanId,
                JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengubah promo", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"PROMO_DELETE"})
    @Operation(summary = "Menghapus promo")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable("id") Long id) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        promoService.delete(id, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus promo", null));
    }

    @PostMapping("/{id}/publish")
    @JwtRequired(permissions = {"PROMO_PUBLISH"})
    @Operation(summary = "Publikasi promo & kirim notifikasi FCM ke pelanggan")
    public ResponseEntity<BaseResponse<Integer>> publish(
            @PathVariable("id") Long id,
            @RequestBody(required = false) PublishPromoRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        int count = promoService.publish(id, perusahaanId,
                request != null ? request.getTitle() : null,
                request != null ? request.getMessage() : null,
                JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success(
                "Promo dipublikasikan ke " + count + " pelanggan", count));
    }

    @PostMapping("/evaluasi")
    @JwtRequired(permissions = {"PROMO_CREATE"})
    @Operation(summary = "Evaluasi promo valid untuk keranjang", description = "Mengembalikan daftar promo yang valid beserta estimasi diskon")
    public ResponseEntity<BaseResponse<List<PromoValidResponse>>> evaluasi(
            @Valid @RequestBody EvaluasiPromoRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        Long cabangId = tenantResolver.currentCabangId();
        List<PromoValidResponse> data = promoService.evaluasi(request, perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengevaluasi promo", data));
    }

    @PostMapping("/apply/transaksi/{transaksiId}/{promoId}")
    @JwtRequired(permissions = {"PROMO_CREATE"})
    @Operation(summary = "Terapkan promo pada transaksi servis")
    public ResponseEntity<BaseResponse<BigDecimal>> applyToTransaksi(
            @PathVariable("transaksiId") Long transaksiId,
            @PathVariable("promoId") Long promoId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        BigDecimal diskon = promoService.applyToTransaksi(transaksiId, promoId, perusahaanId,
                JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Promo berhasil diterapkan", diskon));
    }

    @PostMapping("/apply/penjualan/{penjualanId}/{promoId}")
    @JwtRequired(permissions = {"PROMO_CREATE"})
    @Operation(summary = "Terapkan promo pada penjualan barang")
    public ResponseEntity<BaseResponse<BigDecimal>> applyToPenjualan(
            @PathVariable("penjualanId") Long penjualanId,
            @PathVariable("promoId") Long promoId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        BigDecimal diskon = promoService.applyToPenjualan(penjualanId, promoId, perusahaanId,
                JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Promo berhasil diterapkan", diskon));
    }

    @PostMapping("/apply-kode/transaksi/{transaksiId}")
    @JwtRequired(permissions = {"PROMO_CREATE"})
    @Operation(summary = "Terapkan promo pada transaksi servis berdasarkan kode voucher")
    public ResponseEntity<BaseResponse<PromoValidResponse>> applyToTransaksiByKode(
            @PathVariable("transaksiId") Long transaksiId,
            @Valid @RequestBody ApplyPromoByKodeRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        PromoValidResponse data = promoService.applyToTransaksiByKode(transaksiId, request.getKode(),
                perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Promo berhasil diterapkan", data));
    }

    @PostMapping("/apply-kode/penjualan/{penjualanId}")
    @JwtRequired(permissions = {"PROMO_CREATE"})
    @Operation(summary = "Terapkan promo pada penjualan barang berdasarkan kode voucher")
    public ResponseEntity<BaseResponse<PromoValidResponse>> applyToPenjualanByKode(
            @PathVariable("penjualanId") Long penjualanId,
            @Valid @RequestBody ApplyPromoByKodeRequest request) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        PromoValidResponse data = promoService.applyToPenjualanByKode(penjualanId, request.getKode(),
                perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Promo berhasil diterapkan", data));
    }

    @DeleteMapping("/transaksi/{transaksiId}")
    @JwtRequired(permissions = {"PROMO_DELETE"})
    @Operation(summary = "Lepas promo dari transaksi servis (kembalikan kuota & usage)")
    public ResponseEntity<BaseResponse<Void>> removeFromTransaksi(
            @PathVariable("transaksiId") Long transaksiId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        promoService.removeFromTransaksi(transaksiId, perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Promo berhasil dilepas dari transaksi", null));
    }

    @DeleteMapping("/penjualan/{penjualanId}")
    @JwtRequired(permissions = {"PROMO_DELETE"})
    @Operation(summary = "Lepas promo dari penjualan barang (kembalikan kuota & usage)")
    public ResponseEntity<BaseResponse<Void>> removeFromPenjualan(
            @PathVariable("penjualanId") Long penjualanId) {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return unauthorized();
        }
        promoService.removeFromPenjualan(penjualanId, perusahaanId, JwtContext.getCurrentUserId());
        return ResponseEntity.ok(BaseResponse.success("Promo berhasil dilepas dari penjualan", null));
    }

    private <T> ResponseEntity<BaseResponse<T>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
    }
}
