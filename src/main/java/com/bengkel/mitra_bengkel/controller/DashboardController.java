package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.dashboard.DashboardStatsResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.DashboardService;
import com.bengkel.mitra_bengkel.util.JwtContext;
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
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard API", description = "API untuk mengelola data dashboard dan statistik")
public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);
    private final DashboardService dashboardService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_DASHBOARD"})
    @Operation(summary = "Mengambil ringkasan dashboard hari ini",
            description = "Mengembalikan 6 ringkasan: transaksi servis (belum lunas/lunas), penjualan, pembelian, stok menipis, antrian WAITING, booking BOOKED")
    public ResponseEntity<BaseResponse<DashboardStatsResponse>> getDashboardStats() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        Long cabangId = tenantResolver.currentCabangId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getDashboardStats - userEmail: {}, perusahaanId: {}, cabangId: {}",
                JwtContext.getCurrentUserEmail(), perusahaanId, cabangId);

        DashboardStatsResponse stats = dashboardService.getDashboardStats(perusahaanId, cabangId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil dashboard stats", stats));
    }
}
