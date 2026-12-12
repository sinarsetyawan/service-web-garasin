package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.dto.MasterDataResponse;
import com.bengkel.mitra_bengkel.dto.SatuanResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.master_data.CreateMasterDataRequest;
import com.bengkel.mitra_bengkel.dto.master_data.UpdateMasterDataRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.MasterDataService;
import com.bengkel.mitra_bengkel.annotation.JwtRequired;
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
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/master-data")
@RequiredArgsConstructor
@Tag(name = "Master Data API", description = "API untuk mengelola data master sistem")
public class MasterDataController {

    private final MasterDataService masterDataService;
    private final TenantResolver tenantResolver;
    private static final Logger log = LoggerFactory.getLogger(MasterDataController.class);

    // ─── CRUD Master Data (Multi-tenant) ─────────────────────────────────────

    @GetMapping("/list")
    @JwtRequired
    @Operation(summary = "List master data dengan pagination + filter",
               description = "Endpoint paginated untuk mengelola master data per perusahaan dengan filter key/search/status")
    public ResponseEntity<BaseResponse<PaginationResponse<MasterDataResponse>>> getAllMasterData(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "key", required = false) String key,
            @RequestParam(value = "status", required = false) Integer status) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getAllMasterData - page: {}, perPage: {}, search: {}, key: {}, status: {}, perusahaanId: {}",
                page, perPage, search, key, status, perusahaanId);
        PaginationResponse<MasterDataResponse> response = masterDataService.getAllMasterDataWithPagination(
                page, perPage, search, key, status, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data master", response));
    }

    @GetMapping("/keys")
    @JwtRequired
    @Operation(summary = "Daftar distinct key untuk autocomplete",
               description = "Mengambil semua key unik master data untuk perusahaan login")
    public ResponseEntity<BaseResponse<List<String>>> getDistinctKeys() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        List<String> keys = masterDataService.getDistinctKeys(perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil daftar key", keys));
    }

    @PostMapping
    @JwtRequired(permissions = {"MASTER_CREATE"})
    @Operation(summary = "Menambah master data baru", description = "Endpoint untuk menambah master data ke perusahaan login")
    public ResponseEntity<BaseResponse<MasterDataResponse>> createMasterData(
            @Parameter(description = "Data master baru", required = true) @Valid @RequestBody CreateMasterDataRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createMasterData payload: {}", request);
        MasterDataResponse response = masterDataService.saveMasterData(request, perusahaanId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah master data baru", response));
    }

    @PostMapping("/update-master-data")
    @JwtRequired(permissions = {"MASTER_UPDATE"})
    @Operation(summary = "Mengupdate master data", description = "Endpoint untuk mengupdate data master berdasarkan ID (di body)")
    public ResponseEntity<BaseResponse<MasterDataResponse>> updateMasterData(
            @Parameter(description = "Data master yang akan diupdate", required = true) @Valid @RequestBody UpdateMasterDataRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request updateMasterData - id: {}, payload: {}", request.getId(), request);
        MasterDataResponse response = masterDataService.updateMasterData(request.getId(), request, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate master data", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"MASTER_DELETE"})
    @Operation(summary = "Menghapus master data", description = "Endpoint untuk menghapus master data berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteMasterData(
            @Parameter(description = "ID Master Data", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteMasterData - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = masterDataService.deleteMasterData(id, perusahaanId);
        if (deleted) {
            return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus master data", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Master data tidak ditemukan"));
        }
    }

    // ─── Legacy endpoints (read-only, dipertahankan untuk backward compat) ───

    @GetMapping("/satuan")
    @JwtRequired
    @Operation(summary = "Mengambil data master satuan", description = "Endpoint untuk mengambil data master semua jenis satuan")
    public ResponseEntity<BaseResponse<List<SatuanResponse>>> getSatuan() {
        log.info("Request getSatuan - userEmail: {}", JwtContext.getCurrentUserEmail());
        List<SatuanResponse> responseList = masterDataService.getAllSatuan();

        log.info("Response getSatuan: {} data ditemukan", responseList.size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data master satuan", responseList));
    }

    @GetMapping("/tarif-config")
    @JwtRequired
    @Operation(summary = "Mengambil konfigurasi tarif (pajak% & fee platform)",
               description = "Endpoint untuk kalkulasi total transaksi realtime di sisi klien. Nilai diambil dari master_data dengan prioritas tenant lalu fallback global, identik dengan logika TransaksiService.")
    public ResponseEntity<BaseResponse<Map<String, BigDecimal>>> getTarifConfig() {
        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        log.info("Request getTarifConfig - perusahaanId: {}", perusahaanId);
        Map<String, BigDecimal> config = masterDataService.getTarifConfig(perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil konfigurasi tarif", config));
    }

    @GetMapping
    @JwtRequired
    @Operation(summary = "Mengambil data master berdasarkan key", description = "Endpoint untuk mengambil data master berdasarkan key tertentu (hanya data aktif)")
    public ResponseEntity<BaseResponse<List<MasterDataResponse>>> getMasterDataByKey(
            @Parameter(description = "Key untuk mengambil data master (contoh: jenis_kendaraan)") @RequestParam String key) {

        log.info("Request getMasterDataByKey - key: {}, userEmail: {}", key,
                JwtContext.getCurrentUserEmail());

        if (key == null || key.trim().isEmpty()) {
            log.warn("Response getMasterDataByKey: parameter key kosong");
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Parameter key tidak boleh kosong"));
        }

        List<MasterDataResponse> masterDataList = masterDataService.getByKey(key.trim());

        if (masterDataList.isEmpty()) {
            log.info("Response getMasterDataByKey: data tidak ditemukan (key={})", key);
            return ResponseEntity.ok(BaseResponse.success("Data master tidak ditemukan", masterDataList));
        }

        log.info("Response getMasterDataByKey: {} data ditemukan (key={})", masterDataList.size(), key);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data master", masterDataList));
    }

    @GetMapping("/all")
    @JwtRequired
    @Operation(summary = "Mengambil semua data master berdasarkan key", description = "Endpoint untuk mengambil semua data master berdasarkan key tertentu (termasuk data tidak aktif)")

    public ResponseEntity<BaseResponse<List<MasterDataResponse>>> getAllMasterDataByKey(
            @Parameter(description = "Key untuk mengambil semua data master") @RequestParam String key) {

        log.info("Request getAllMasterDataByKey - key: {}, userEmail: {}", key,
                JwtContext.getCurrentUserEmail());

        if (key == null || key.trim().isEmpty()) {
            log.warn("Response getAllMasterDataByKey: parameter key kosong");
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Parameter key tidak boleh kosong"));
        }

        List<MasterDataResponse> masterDataList = masterDataService.getAllByKey(key.trim());

        log.info("Response getAllMasterDataByKey: {} data ditemukan (key={})", masterDataList.size(), key);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil semua data master", masterDataList));
    }

    @GetMapping("/search/{key}")
    @JwtRequired
    @Operation(summary = "Search master data by key with user priority (Async)", description = "Endpoint untuk mencari master data berdasarkan key dengan prioritas user secara asynchronous. "
            +
            "Jika ditemukan data dengan id_user yang sama dengan current user, maka ambil yang user-specific. " +
            "Jika tidak ada, maka ambil yang global (id_user null). " +
            "Menggunakan async processing dengan SecurityContext propagation.")

    public ResponseEntity<BaseResponse<List<MasterDataResponse>>> searchByKeyWithUserPriority(
            @Parameter(description = "Key to search", required = true) @PathVariable("key") String key) {

        log.info("Request searchByKeyWithUserPriority - key: {}", key);

        // Validasi input
        if (key == null || key.trim().isEmpty()) {
            log.warn("Response searchByKeyWithUserPriority: parameter key kosong");
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Parameter key tidak boleh kosong"));
        }

        List<MasterDataResponse> masterDataList = masterDataService.getByKey(key.trim());

        if (masterDataList.isEmpty()) {
            log.info("Response searchByKeyWithUserPriority: data tidak ditemukan (key={})", key);
            return ResponseEntity.ok(BaseResponse.success("Data master tidak ditemukan", masterDataList));
        }

        log.info("Response searchByKeyWithUserPriority: {} data ditemukan (key={})", masterDataList.size(), key);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data master", masterDataList));
    }

}