package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.transaksibarang.TransaksiBarangResponse;
import com.bengkel.mitra_bengkel.service.TransaksiBarangService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transaksi-barang")
@RequiredArgsConstructor
@Tag(name = "Transaksi Barang API", description = "API untuk melihat detail barang per transaksi")
public class TransaksiBarangController {

    private static final Logger log = LoggerFactory.getLogger(TransaksiBarangController.class);
    private final TransaksiBarangService transaksiBarangService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_TRANSAKSI_BARANG"})
    @Operation(summary = "Mengambil daftar detail barang per transaksi dengan pagination",
               description = "Endpoint untuk mengambil daftar barang yang keluar melalui transaksi")
    public ResponseEntity<BaseResponse<PaginationResponse<TransaksiBarangResponse>>> getTransaksiBarang(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "idBarang", required = false) Long idBarang,
            @RequestParam(value = "idTransaksi", required = false) Long idTransaksi,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getTransaksiBarang - page: {}, perPage: {}, idBarang: {}, idTransaksi: {}, search: {}, startDate: {}, endDate: {}, perusahaanId: {}",
                page, perPage, idBarang, idTransaksi, search, startDate, endDate, perusahaanId);

        PaginationResponse<TransaksiBarangResponse> result = transaksiBarangService.getAllWithPagination(
                page, perPage, idBarang, idTransaksi, search, startDate, endDate, perusahaanId, cabangId);

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data transaksi barang", result));
    }
}
