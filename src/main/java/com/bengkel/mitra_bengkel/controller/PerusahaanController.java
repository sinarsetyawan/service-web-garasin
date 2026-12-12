package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.perusahaan.ActivatePerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.perusahaan.CreatePerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.perusahaan.PerusahaanResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.LogoStorageService;
import com.bengkel.mitra_bengkel.service.PerusahaanService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

@RestController
@RequestMapping("/api/perusahaan")
@RequiredArgsConstructor
@Tag(name = "Perusahaan API", description = "API untuk mengelola data perusahaan (admin-only)")
public class PerusahaanController {

    private static final Logger log = LoggerFactory.getLogger(PerusahaanController.class);
    private final PerusahaanService perusahaanService;
    private final LogoStorageService logoStorage;

    // ════════════════════════════════════════════════════════════════════════════
    // ADMIN — superadmin only, tidak ada scope perusahaan/cabang
    // ════════════════════════════════════════════════════════════════════════════

    @GetMapping("/admin")
    @JwtRequired(permissions = {"MENU_PERUSAHAAN"})
    @Operation(summary = "Mengambil semua perusahaan (superadmin)",
               description = "Endpoint level superadmin untuk mengambil semua data perusahaan tanpa scope. Filter opsional: search.")
    public ResponseEntity<BaseResponse<PaginationResponse<PerusahaanResponse>>> getAllPerusahaanWithAdmin(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search) {

        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request getAllPerusahaanWithAdmin - page: {}, perPage: {}, search: {}, currentUserId: {}",
                page, perPage, search, currentUserId);

        PaginationResponse<PerusahaanResponse> result = perusahaanService.getAllPerusahaan(page, perPage, search, currentUserId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data perusahaan", result));
    }

    @PostMapping("/admin")
    @JwtRequired(roles = {"SuperAdmin"})
    @Operation(summary = "Menambah perusahaan baru (superadmin)",
               description = "Membuat perusahaan baru tanpa scope. Status platform otomatis di-set ke ACTIVE.")
    public ResponseEntity<BaseResponse<PerusahaanResponse>> createPerusahaanWithAdmin(
            @Parameter(description = "Data perusahaan baru", required = true) @Valid @RequestBody CreatePerusahaanRequest request) {

        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request createPerusahaanWithAdmin - nama: {}, currentUserId: {}", request.getNamaPerusahaan(), currentUserId);

        PerusahaanResponse response = perusahaanService.createPerusahaanAsync(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah perusahaan baru", response));
    }

    @PostMapping("/admin/update-perusahaan/{id}")
    @JwtRequired(permissions = {"PERUSAHAAN_UPDATE"})
    @Operation(summary = "Mengupdate perusahaan (superadmin)",
               description = "Update data perusahaan tanpa scope.")
    public ResponseEntity<BaseResponse<PerusahaanResponse>> updatePerusahaanWithAdmin(
            @Parameter(description = "ID Perusahaan", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Data perusahaan yang akan diupdate", required = true) @Valid @RequestBody CreatePerusahaanRequest request) {

        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request updatePerusahaanWithAdmin - id: {}, currentUserId: {}", id, currentUserId);

        PerusahaanResponse response = perusahaanService.updatePerusahaanAsync(id, request, currentUserId);
        if (response != null) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate perusahaan", response));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Perusahaan tidak ditemukan", "Data tidak ditemukan"));
    }

    @DeleteMapping("/admin/{id}")
    @JwtRequired(roles = {"SuperAdmin"})
    @Operation(summary = "Menonaktifkan perusahaan (superadmin)",
               description = "Menonaktifkan perusahaan (statusPlatform='INACTIVE') tanpa scope. Data perusahaan tetap dipertahankan.")
    public ResponseEntity<BaseResponse<Void>> deactivatePerusahaanWithAdmin(
            @Parameter(description = "ID Perusahaan", required = true) @PathVariable("id") Long id) {

        log.info("Request deactivatePerusahaanWithAdmin - id: {}", id);
        Boolean deactivated = perusahaanService.deactivatePerusahaan(id);
        if (deactivated) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menonaktifkan perusahaan", null));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Not Found", "Perusahaan tidak ditemukan"));
    }

    @PostMapping("/admin/{id}/activate")
    @JwtRequired(roles = {"SuperAdmin"})
    @Operation(summary = "Mengaktifkan kembali perusahaan (superadmin)",
               description = "Mengembalikan statusPlatform ke ACTIVE dan mengosongkan jadwal cascade "
                       + "(grace/limited/suspended/terminated) sehingga tenant dapat beroperasi kembali. "
                       + "Opsional sekaligus menandai seluruh tagihan tertunggak sebagai lunas.")
    public ResponseEntity<BaseResponse<Void>> activatePerusahaanWithAdmin(
            @Parameter(description = "ID Perusahaan", required = true) @PathVariable("id") Long id,
            @Parameter(description = "Opsi aktivasi") @RequestBody(required = false) ActivatePerusahaanRequest request) {

        boolean lunasiTagihan = request != null && Boolean.TRUE.equals(request.getLunasiTagihan());
        log.info("Request activatePerusahaanWithAdmin - id: {}, lunasiTagihan: {}", id, lunasiTagihan);

        Integer tagihanDilunasi = perusahaanService.activatePerusahaan(id, lunasiTagihan);
        if (tagihanDilunasi == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Perusahaan tidak ditemukan"));
        }

        String pesan = tagihanDilunasi > 0
                ? "Berhasil mengaktifkan perusahaan dan melunasi " + tagihanDilunasi + " tagihan"
                : "Berhasil mengaktifkan perusahaan";
        return ResponseEntity.ok(BaseResponse.success(pesan, null));
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Serve logo (publik — di-exclude dari JwtInterceptor di WebConfig)
    // ════════════════════════════════════════════════════════════════════════════

    @GetMapping("/logo/{filename}")
    @Operation(summary = "Mengambil file logo perusahaan (publik)")
    public ResponseEntity<byte[]> getLogo(@PathVariable("filename") String filename) {
        Path file = logoStorage.resolveForServe(filename);
        if (file == null || !Files.isReadable(file)) {
            return ResponseEntity.notFound().build();
        }
        try {
            byte[] data = Files.readAllBytes(file);
            return ResponseEntity.ok()
                    .contentType(MediaType.valueOf("image/webp"))
                    .header("X-Content-Type-Options", "nosniff")
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                    .body(data);
        } catch (IOException e) {
            log.warn("Gagal membaca file logo: {}", filename, e);
            return ResponseEntity.notFound().build();
        }
    }

    // ════════════════════════════════════════════════════════════════════════════
    // Detail
    // ════════════════════════════════════════════════════════════════════════════

    @GetMapping("/{id}")
    // MENU_PROFILE: halaman profil Admin memuat data perusahaannya sendiri
    // (scope dijaga assertTenantScope di service).
    @JwtRequired(permissions = {"MENU_PERUSAHAAN", "MENU_PROFILE"})
    @Operation(summary = "Mengambil detail perusahaan berdasarkan ID")
    public ResponseEntity<BaseResponse<PerusahaanResponse>> getPerusahaanById(
            @Parameter(description = "ID Perusahaan", required = true) @PathVariable("id") Long id) {

        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request getPerusahaanById - id: {}, currentUserId: {}", id, currentUserId);

        PerusahaanResponse response = perusahaanService.getPerusahaanByIdAsync(id, currentUserId);
        if (response != null) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data perusahaan", response));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Perusahaan tidak ditemukan", "Data tidak ditemukan"));
    }

    @PostMapping("/{id}/generate-kode-langganan")
    @JwtRequired(permissions = {"PERUSAHAAN_UPDATE"})
    @Operation(summary = "Generate kode langganan perusahaan",
               description = "Membuat kode langganan berurutan (0001, 0002, ...) jika belum ada. "
                       + "Kode dipakai pelanggan saat registrasi di aplikasi Garasin.")
    public ResponseEntity<BaseResponse<PerusahaanResponse>> generateKodeLangganan(
            @Parameter(description = "ID Perusahaan", required = true) @PathVariable("id") Long id) {

        Long currentUserId = JwtContext.getCurrentUserId();
        log.info("Request generateKodeLangganan - id: {}, currentUserId: {}", id, currentUserId);

        PerusahaanResponse response = perusahaanService.generateKodeLanggananAsync(id, currentUserId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil membuat kode perusahaan", response));
    }
}
