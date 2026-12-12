package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.MasterDataResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.master_data.CreateMasterDataRequest;
import com.bengkel.mitra_bengkel.dto.master_data.UpdateMasterDataRequest;
import com.bengkel.mitra_bengkel.entity.MasterData;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.MasterDataRepository;
import com.bengkel.mitra_bengkel.dto.SatuanResponse;
import com.bengkel.mitra_bengkel.repository.SatuanRepository;
import com.bengkel.mitra_bengkel.entity.Satuan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class MasterDataService {

    private final MasterDataRepository masterDataRepository;
    private final SatuanRepository satuanRepository;

    /**
     * Get all master data by key (active only)
     */
    public List<MasterDataResponse> getByKey(String key) {
        log.info("Getting master data by key: {}", key);
        List<MasterData> masterDataList = masterDataRepository.findByKeyAndIsActive(key);

        return masterDataList.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get all master data by key (including inactive)
     */
    public List<MasterDataResponse> getAllByKey(String key) {
        log.info("Getting all master data by key: {}", key);

        List<MasterData> masterDataList = masterDataRepository.findByKey(key);

        return masterDataList.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Ambil nilai numerik master data berdasarkan key — prioritas nilai milik
     * perusahaan (tenant), fallback ke nilai global (perusahaan null).
     * Default {@link BigDecimal#ZERO} jika tidak ada / tidak valid.
     */
    public BigDecimal getNumericValue(Long perusahaanId, String key) {
        Optional<MasterData> opt = masterDataRepository.findFirstByPerusahaanIdAndKey(perusahaanId, key);
        if (!opt.isPresent()) {
            opt = masterDataRepository.findFirstByPerusahaanIdIsNullAndKey(key);
        }
        if (opt.isPresent()) {
            try {
                return new BigDecimal(opt.get().getValue());
            } catch (NumberFormatException e) {
                log.warn("Nilai {} dari master_data tidak valid: {}", key, opt.get().getValue());
            }
        }
        return BigDecimal.ZERO;
    }

    /**
     * Konfigurasi tarif (pajak% & fee platform) untuk kalkulasi total transaksi.
     * Memakai logika resolusi yang sama dengan TransaksiService agar hasil identik.
     */
    public Map<String, BigDecimal> getTarifConfig(Long perusahaanId) {
        Map<String, BigDecimal> config = new LinkedHashMap<>();
        config.put("pajakPersen", getNumericValue(perusahaanId, "pajak"));
        config.put("feePlatform", getNumericValue(perusahaanId, "fee_platform"));
        return config;
    }

    /**
     * Convert entity to response DTO
     */
    private MasterDataResponse convertToResponse(MasterData masterData) {
        LocalDateTime createdAt = masterData.getCreatedAt();
        LocalDateTime updatedAt = masterData.getUpdatedAt();
        if (createdAt == null && updatedAt != null) {
            createdAt = updatedAt;
        }
        return MasterDataResponse.builder()
                .id(masterData.getId())
                .perusahaanId(masterData.getPerusahaan() != null ? masterData.getPerusahaan().getId() : null)
                .key(masterData.getKey())
                .value(masterData.getValue())
                .description(masterData.getDescription())
                .is_active(masterData.getIsActive())
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
    }

    /** Nilai perusahaanId dari request body (superadmin); null = parameter global. */
    private Perusahaan toPerusahaanRef(Long perusahaanId) {
        if (perusahaanId == null) return null;
        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        return perusahaan;
    }

    /**
     * Get all master data dengan pagination + filter (key, search, status) — multi-tenant
     */
    public PaginationResponse<MasterDataResponse> getAllMasterDataWithPagination(
            int page, int perPage, String search, String key, Integer status, Long perusahaanId) {
        log.info("Mengambil master data pagination - page: {}, perPage: {}, search: {}, key: {}, status: {}",
                page, perPage, search, key, status);

        // Prefix search (keyword%) agar bisa pakai index B-tree (tidak full scan)
        String searchParam = (search != null && !search.trim().isEmpty()) ? search.trim() + "%" : null;
        String keyParam = (key != null && !key.trim().isEmpty()) ? key.trim() : null;

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("key").ascending().and(Sort.by("value").ascending()));

        Page<MasterData> result = masterDataRepository.findAllWithFilter(
                perusahaanId, keyParam, searchParam, status, pageable);

        List<MasterDataResponse> data = result.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<MasterDataResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .hasNext(result.hasNext())
                .hasPrevious(result.hasPrevious())
                .build();
    }

    /**
     * Daftar distinct key untuk autocomplete UI — global (superadmin level)
     */
    public List<String> getDistinctKeys(Long perusahaanId) {
        return masterDataRepository.findDistinctKeys();
    }

    /**
     * Create master data baru
     */
    @Transactional
    public MasterDataResponse saveMasterData(CreateMasterDataRequest request, Long perusahaanId) {
        log.info("Membuat master data baru: key={}, value={}", request.getKey(), request.getValue());

        MasterData entity = MasterData.builder()
                .key(request.getKey().trim())
                .value(request.getValue().trim())
                .description(request.getDescription())
                .isActive(request.getIsActive() != null ? request.getIsActive() : 1)
                .perusahaan(toPerusahaanRef(request.getPerusahaanId()))
                .build();

        MasterData saved = masterDataRepository.save(entity);
        log.info("Master data tersimpan ID: {}", saved.getId());
        return convertToResponse(saved);
    }

    /**
     * Update master data — superadmin level (tanpa tenant filter)
     */
    @Transactional
    public MasterDataResponse updateMasterData(Long id, UpdateMasterDataRequest request, Long perusahaanId) {
        log.info("Update master data ID: {} - key={}, value={}", id, request.getKey(), request.getValue());

        MasterData entity = masterDataRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Master data tidak ditemukan"));

        entity.setKey(request.getKey().trim());
        entity.setValue(request.getValue().trim());
        entity.setDescription(request.getDescription());
        if (request.getIsActive() != null) {
            entity.setIsActive(request.getIsActive());
        }
        entity.setPerusahaan(toPerusahaanRef(request.getPerusahaanId()));

        MasterData updated = masterDataRepository.save(entity);
        return convertToResponse(updated);
    }

    /**
     * Delete master data — superadmin level (tanpa tenant filter)
     */
    @Transactional
    public Boolean deleteMasterData(Long id, Long perusahaanId) {
        log.info("Delete master data ID: {}", id);
        MasterData entity = masterDataRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Master data tidak ditemukan"));
        masterDataRepository.delete(entity);
        return true;
    }

    /**
     * Get all Satuan data
     */
    public List<SatuanResponse> getAllSatuan() {
        log.info("Getting all satuan data");
        List<Satuan> satuanList = satuanRepository.findAll();

        return satuanList.stream().map(satuan -> SatuanResponse.builder()
                .id(satuan.getId())
                .kodeSatuan(satuan.getKodeSatuan())
                .namaSatuan(satuan.getNamaSatuan())
                .deskripsi(satuan.getDeskripsi())
                .createdAt(satuan.getCreatedAt())
                .build())
                .collect(Collectors.toList());
    }
}