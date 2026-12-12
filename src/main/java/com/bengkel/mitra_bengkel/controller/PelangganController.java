package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.pelanggan.CreateKendaraanPelangganRequest;
import com.bengkel.mitra_bengkel.dto.pelanggan.CreatePelangganRequest;
import com.bengkel.mitra_bengkel.dto.pelanggan.LinkPelangganRequest;
import com.bengkel.mitra_bengkel.dto.pelanggan.PelangganLookupResponse;
import com.bengkel.mitra_bengkel.dto.pelanggan.PelangganResponse;
import com.bengkel.mitra_bengkel.dto.pelanggan.UpdateKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.PelangganService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/pelanggan")
@RequiredArgsConstructor

@Tag(name = "Pelanggan API", description = "API untuk mengelola data pelanggan bengkel")
public class PelangganController {

        private final PelangganService pelangganService;
        private static final Logger log = LoggerFactory.getLogger(PelangganController.class);

        @GetMapping
        @JwtRequired(permissions = {"MENU_PELANGGAN"})
        @Operation(summary = "Mengambil daftar pelanggan", description = "Endpoint untuk mengambil daftar pelanggan")
        public ResponseEntity<BaseResponse<PaginationResponse<PelangganResponse>>> getAllPelanggan(
                        @RequestParam(defaultValue = "1") int page,
                        @RequestParam(defaultValue = "10") int limit,
                        @RequestParam(required = false) String search,
                        @RequestParam(required = false) String searchType,
                        @RequestParam(required = false) String status) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request getAllPelanggan - userId: {}, page: {}, limit: {}, search: {}, status: {}",
                                currentUserId, page, limit, search, status);

                PaginationResponse<PelangganResponse> stats = pelangganService
                                .getAllPelanggan(page, limit, search, status, currentUserId);

                log.info("Response getAllPelanggan: {} data ditemukan", stats.getData().size());
                return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil daftar pelanggan", stats));
        }

        @GetMapping("/{id}")
        @JwtRequired(permissions = {"MENU_PELANGGAN"})
        @Operation(summary = "Mengambil pelanggan berdasarkan ID", description = "Endpoint untuk mengambil data pelanggan berdasarkan ID")
        public ResponseEntity<BaseResponse<PelangganResponse>> getPelangganById(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request getPelangganById - id: {}, userId: {}", id, currentUserId);

                PelangganResponse pelangganResponse = pelangganService.getPelangganByIdAsync(id, currentUserId);
                if (pelangganResponse != null) {
                        log.info("Response getPelangganById: pelanggan ditemukan (id={})", id);
                        return ResponseEntity.ok(
                                        BaseResponse.success("Berhasil mengambil data pelanggan", pelangganResponse));
                } else {
                        log.warn("Response getPelangganById: pelanggan tidak ditemukan (id={})", id);
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body(BaseResponse.error("Pelanggan tidak ditemukan", "Data tidak ditemukan"));
                }
        }

        @PostMapping
        @JwtRequired(permissions = {"PELANGGAN_CREATE"})
        @Operation(summary = "Menambah pelanggan baru", description = "Endpoint untuk menambah pelanggan baru ke database")
        public ResponseEntity<BaseResponse<PelangganResponse>> createPelanggan(
                        @Parameter(description = "Data pelanggan baru", required = true) @Valid @RequestBody CreatePelangganRequest request) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request createPelanggan - namaPelanggan: {}, userId: {}", request.getNamaPelanggan(),
                                currentUserId);

                PelangganResponse pelangganResponse = pelangganService.createPelangganAsync(request, currentUserId);
                log.info("Response createPelanggan: berhasil menambah pelanggan (nama={})",
                                pelangganResponse.getNamaPelanggan());
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(BaseResponse.success("Berhasil menambah pelanggan baru", pelangganResponse));
        }

        @PutMapping("/{id}")
        @JwtRequired(permissions = {"PELANGGAN_UPDATE"})
        @Operation(summary = "Mengupdate pelanggan", description = "Endpoint untuk mengupdate data pelanggan berdasarkan ID")
        public ResponseEntity<BaseResponse<PelangganResponse>> updatePelanggan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id,
                        @Parameter(description = "Data pelanggan yang akan diupdate", required = true) @Valid @RequestBody CreatePelangganRequest request) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request updatePelanggan - id: {}, userId: {}", id, currentUserId);

                PelangganResponse pelangganResponse = pelangganService.updatePelangganAsync(id, request, currentUserId);
                if (pelangganResponse != null) {
                        log.info("Response updatePelanggan: berhasil mengupdate pelanggan (id={})", id);
                        return ResponseEntity
                                        .ok(BaseResponse.success("Berhasil mengupdate pelanggan", pelangganResponse));
                } else {
                        log.warn("Response updatePelanggan: pelanggan tidak ditemukan (id={})", id);
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body(BaseResponse.error("Pelanggan tidak ditemukan", "Data tidak ditemukan"));
                }
        }

        @DeleteMapping("/{id}")
        @JwtRequired(permissions = {"PELANGGAN_DELETE"})
        @Operation(summary = "Menghapus pelanggan", description = "Endpoint untuk menghapus pelanggan berdasarkan ID")
        public ResponseEntity<BaseResponse<Void>> deletePelanggan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request deletePelanggan - id: {}, userId: {}", id, currentUserId);

                Boolean deleted = pelangganService.deletePelangganAsync(id, currentUserId);
                if (deleted != null && deleted) {
                        log.info("Response deletePelanggan: berhasil menghapus pelanggan (id={})", id);
                        return ResponseEntity.ok(BaseResponse.success("Berhasil menghapus pelanggan", null));
                } else {
                        log.warn("Response deletePelanggan: pelanggan tidak ditemukan (id={})", id);
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body(BaseResponse.error("Pelanggan tidak ditemukan", "Data tidak ditemukan"));
                }
        }

        @PatchMapping("/{id}/activate")
        @JwtRequired(permissions = {"PELANGGAN_UPDATE"})
        @Operation(summary = "Mengaktifkan kembali pelanggan nonaktif", description = "Endpoint untuk mengaktifkan kembali keanggotaan pelanggan yang dinonaktifkan pada perusahaan aktif")
        public ResponseEntity<BaseResponse<PelangganResponse>> activatePelanggan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request activatePelanggan - id: {}, userId: {}", id, currentUserId);

                PelangganResponse pelangganResponse = pelangganService.activatePelangganMembership(id, currentUserId);
                log.info("Response activatePelanggan: berhasil mengaktifkan pelanggan (id={})", id);
                return ResponseEntity.ok(BaseResponse.success("Berhasil mengaktifkan pelanggan", pelangganResponse));
        }

        @GetMapping("/search")
        @JwtRequired(permissions = {"MENU_PELANGGAN"})
        @Operation(summary = "Mencari pelanggan berdasarkan nama atau nomor telepon", description = "Endpoint untuk mencari pelanggan berdasarkan nama atau nomor telepon")
        public ResponseEntity<BaseResponse<List<PelangganResponse>>> searchPelanggan(
                        @Parameter(description = "Kata kunci pencarian", required = true) @RequestParam String keyword) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request searchPelanggan - keyword: {}, userId: {}", keyword, currentUserId);

                List<PelangganResponse> pelangganList = pelangganService.searchPelangganAsync(keyword, currentUserId);
                log.info("Response searchPelanggan: {} data ditemukan", pelangganList.size());
                return ResponseEntity.ok(BaseResponse.success("Berhasil mencari data pelanggan", pelangganList));
        }

        @GetMapping("/lookup")
        @JwtRequired(permissions = {"MENU_PELANGGAN"})
        @Operation(summary = "Deteksi identitas pelanggan global", description = "Mengecek apakah email/no_hp sudah terdaftar sebagai pelanggan (lintas perusahaan). Dipakai untuk mendeteksi pelanggan existing sebelum dibuat/ditautkan.")
        public ResponseEntity<BaseResponse<PelangganLookupResponse>> lookupPelanggan(
                        @RequestParam(value = "email", required = false) String email,
                        @RequestParam(value = "noHp", required = false) String noHp) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request lookupPelanggan - email: {}, noHp: {}, userId: {}", email, noHp, currentUserId);

                PelangganLookupResponse result = pelangganService.lookup(email, noHp, currentUserId);
                return ResponseEntity.ok(BaseResponse.success("Berhasil melakukan pengecekan pelanggan", result));
        }

        @PostMapping("/link")
        @JwtRequired(permissions = {"PELANGGAN_CREATE"})
        @Operation(summary = "Menautkan pelanggan ke perusahaan aktif", description = "Menautkan identitas pelanggan global yang sudah ada ke perusahaan aktif tanpa membuat data baru (dipanggil setelah konfirmasi hasil lookup).")
        public ResponseEntity<BaseResponse<PelangganResponse>> linkPelanggan(
                        @Parameter(description = "Data pelanggan yang akan ditautkan", required = true) @Valid @RequestBody LinkPelangganRequest request) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request linkPelanggan - pelangganId: {}, userId: {}", request.getPelangganId(),
                                currentUserId);

                PelangganResponse response = pelangganService.linkPelanggan(request.getPelangganId(), currentUserId);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(BaseResponse.success("Berhasil menautkan pelanggan ke perusahaan", response));
        }

        @GetMapping("/histori-service")
        @JwtRequired(permissions = {"MENU_PELANGGAN"})
        @Operation(summary = "Mengambil riwayat transaksi pelanggan dengan pagination", description = "Endpoint untuk mengambil riwayat transaksi berdasarkan ID pelanggan dengan pagination dan filter")
        public ResponseEntity<BaseResponse<PaginationResponse<PelangganResponse.RiwayatTransaksiResponse>>> getHistoriService(
                        @Parameter(description = "ID pelanggan", required = true) @RequestParam("id") Long id,
                        @RequestParam(value = "page", defaultValue = "1") int page,
                        @RequestParam(value = "perPage", defaultValue = "10") int perPage,
                        @RequestParam(value = "search", required = false) String search,
                        @RequestParam(value = "startDate", required = false) String startDate,
                        @RequestParam(value = "endDate", required = false) String endDate) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info(
                                "Request getHistoriService - pelangganId: {}, page: {}, perPage: {}, search: {}, startDate: {}, endDate: {}",
                                id, page, perPage, search, startDate, endDate);

                PaginationResponse<PelangganResponse.RiwayatTransaksiResponse> paginationResponse = pelangganService
                                .getRiwayatTransaksiAsync(id, page, perPage, search, startDate, endDate, currentUserId);
                log.info("Response getHistoriService: {} data ditemukan", paginationResponse.getData().size());
                return ResponseEntity
                                .ok(BaseResponse.success("Berhasil mengambil riwayat transaksi", paginationResponse));
        }

        @GetMapping("/histori-service/detail/{id}")
        @JwtRequired(permissions = {"MENU_PELANGGAN"})
        @Operation(summary = "Mengambil detail riwayat transaksi", description = "Endpoint untuk mengambil detail transaksi servis termasuk daftar layanan dan barang")
        public ResponseEntity<BaseResponse<PelangganResponse.HistoriServiceDetailResponse>> getHistoriServiceDetail(
                        @Parameter(description = "ID Transaksi", required = true) @PathVariable("id") Long id) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request getHistoriServiceDetail - transaksiId: {}, userId: {}", id, currentUserId);

                PelangganResponse.HistoriServiceDetailResponse detail = pelangganService
                                .getHistoriServiceDetail(id, currentUserId);
                log.info("Response getHistoriServiceDetail: detail ditemukan (transaksiId={})", id);
                return ResponseEntity
                                .ok(BaseResponse.success("Berhasil mengambil detail riwayat transaksi", detail));
        }

        // =========================================================
        // KENDARAAN ENDPOINTS
        // =========================================================

        @PostMapping("/{id}/kendaraan")
        @JwtRequired(permissions = {"PELANGGAN_CREATE"})
        @Operation(summary = "Menambah kendaraan untuk pelanggan", description = "Endpoint untuk menambah kendaraan baru ke pelanggan yang sudah ada")
        public ResponseEntity<BaseResponse<PelangganResponse.KendaraanResponse>> addKendaraan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id,
                        @Parameter(description = "Data kendaraan baru", required = true) @Valid @RequestBody CreateKendaraanPelangganRequest request) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request addKendaraan - pelangganId: {}, userId: {}", id, currentUserId);

                PelangganResponse.KendaraanResponse kendaraanResponse = pelangganService.addKendaraan(id, request,
                                currentUserId);
                log.info("Response addKendaraan: berhasil menambah kendaraan (pelangganId={})", id);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(BaseResponse.success("Berhasil menambah kendaraan", kendaraanResponse));
        }

        @PutMapping("/{id}/kendaraan/{kendaraanId}")
        @JwtRequired(permissions = {"PELANGGAN_UPDATE"})
        @Operation(summary = "Mengupdate kendaraan pelanggan", description = "Endpoint untuk mengupdate data kendaraan berdasarkan ID kendaraan")
        public ResponseEntity<BaseResponse<PelangganResponse.KendaraanResponse>> updateKendaraan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id,
                        @Parameter(description = "ID kendaraan", required = true) @PathVariable("kendaraanId") Long kendaraanId,
                        @Parameter(description = "Data kendaraan yang akan diupdate", required = true) @Valid @RequestBody UpdateKendaraanRequest request) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request updateKendaraan - kendaraanId: {}, pelangganId: {}, userId: {}", kendaraanId, id,
                                currentUserId);

                PelangganResponse.KendaraanResponse kendaraanResponse = pelangganService.updateKendaraan(id,
                                kendaraanId, request, currentUserId);
                log.info("Response updateKendaraan: berhasil mengupdate kendaraan (kendaraanId={})", kendaraanId);
                return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate kendaraan", kendaraanResponse));
        }

        @DeleteMapping("/{id}/kendaraan/{kendaraanId}")
        @JwtRequired(permissions = {"PELANGGAN_DELETE"})
        @Operation(summary = "Menghapus kendaraan pelanggan", description = "Endpoint untuk menghapus kendaraan berdasarkan ID kendaraan")
        public ResponseEntity<BaseResponse<Void>> deleteKendaraan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id,
                        @Parameter(description = "ID kendaraan", required = true) @PathVariable("kendaraanId") Long kendaraanId) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request deleteKendaraan - kendaraanId: {}, pelangganId: {}, userId: {}", kendaraanId, id,
                                currentUserId);

                String message = pelangganService.deleteKendaraan(id, kendaraanId, currentUserId);
                log.info("Response deleteKendaraan: {} (kendaraanId={})", message, kendaraanId);
                return ResponseEntity.ok(BaseResponse.success(message, null));
        }

        @PatchMapping("/{id}/kendaraan/{kendaraanId}/activate")
        @JwtRequired(permissions = {"PELANGGAN_UPDATE"})
        @Operation(summary = "Mengaktifkan kembali kendaraan nonaktif", description = "Endpoint untuk mengaktifkan kembali kendaraan yang dinonaktifkan karena memiliki riwayat servis")
        public ResponseEntity<BaseResponse<PelangganResponse.KendaraanResponse>> activateKendaraan(
                        @Parameter(description = "ID pelanggan", required = true) @PathVariable("id") Long id,
                        @Parameter(description = "ID kendaraan", required = true) @PathVariable("kendaraanId") Long kendaraanId) {
                Long currentUserId = JwtContext.getCurrentUserId();
                log.info("Request activateKendaraan - kendaraanId: {}, pelangganId: {}, userId: {}", kendaraanId, id,
                                currentUserId);

                PelangganResponse.KendaraanResponse kendaraanResponse = pelangganService.activateKendaraan(id,
                                kendaraanId, currentUserId);
                log.info("Response activateKendaraan: berhasil mengaktifkan kendaraan (kendaraanId={})", kendaraanId);
                return ResponseEntity.ok(BaseResponse.success("Berhasil mengaktifkan kendaraan", kendaraanResponse));
        }
}