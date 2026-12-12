package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.cabang.CabangResponse;
import com.bengkel.mitra_bengkel.dto.cabang.CreateCabangRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.util.CabangCodeUtil;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CabangService {

    private static final Logger log = LoggerFactory.getLogger(CabangService.class);

    private final CabangRepository cabangRepository;
    private final TenantResolver tenantResolver;

    public PaginationResponse<CabangResponse> getAllCabang(int page, int size, String search, String status,
            Long currentUserId) {
        if (currentUserId == null) {
            throw new BusinessException("User ID not found in JWT token");
        }

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        int zeroBasedPage = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(zeroBasedPage, PaginationUtil.clampLimit(size), Sort.by(Sort.Direction.DESC, "createdAt"));

        String statusFilter = (status != null && !status.trim().isEmpty()) ? status.trim() : null;

        Page<Cabang> cabangPage;

        if (search != null && !search.trim().isEmpty()) {
            cabangPage = cabangRepository.findAllByPerusahaanIdAndSearchWithOptionalStatus(perusahaan.getId(),
                    search.trim(), statusFilter, pageable);
        } else {
            cabangPage = cabangRepository.findAllByPerusahaanIdWithOptionalStatus(perusahaan.getId(), statusFilter,
                    pageable);
        }

        List<CabangResponse> cabangResponses = cabangPage.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        PaginationResponse.PaginationInfo paginationInfo = new PaginationResponse.PaginationInfo();
        paginationInfo.setCurrent_page((long) page);
        paginationInfo.setPer_page(size);
        paginationInfo.setTotal(cabangPage.getTotalElements());
        paginationInfo.setTotal_pages((long) cabangPage.getTotalPages());
        paginationInfo.setHas_more(cabangPage.hasNext() ? 1L : 0L);

        return PaginationResponse.<CabangResponse>builder()
                .data(cabangResponses)
                .currentPage(page)
                .totalPages(cabangPage.getTotalPages())
                .total(cabangPage.getTotalElements())
                .totalItems(cabangPage.getTotalElements())
                .perPage(size)
                .hasNext(cabangPage.hasNext())
                .hasPrevious(cabangPage.hasPrevious())
                .pagination(paginationInfo)
                .build();
    }

    private CabangResponse convertToResponse(Cabang cabang) {
        return CabangResponse.builder()
                .id(cabang.getId())
                .kodeCabang(cabang.getKodeCabang())
                .namaCabang(cabang.getNamaCabang())
                .alamat(cabang.getAlamat())
                .telepon(cabang.getTelepon())
                .latitude(cabang.getLatitude())
                .longitude(cabang.getLongitude())
                .radiusMeter(cabang.getRadiusMeter())
                .perusahaanId(cabang.getPerusahaan() != null ? cabang.getPerusahaan().getId() : null)
                .namaPerusahaan(cabang.getPerusahaan() != null ? cabang.getPerusahaan().getNamaPerusahaan() : null)
                .status(cabang.getStatus())
                .createdAt(cabang.getCreatedAt())
                .build();
    }

    public CabangResponse getCabangByIdAsync(Long id, Long currentUserId) {
        if (currentUserId == null) {
            log.info("User ID not found");
            throw new BusinessException("User ID not found");
        }

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        return cabangRepository.findByIdAndPerusahaanId(id, perusahaan.getId())
                .map(this::convertToResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cabang dengan ID " + id + " tidak ditemukan untuk perusahaan ini"));
    }

    public CabangResponse createCabangAsync(CreateCabangRequest request, Long currentUserId) {
        if (currentUserId == null)
            throw new BusinessException("User ID not found");

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        Integer lastNomor = cabangRepository.findMaxNomorUrutByPerusahaanId(perusahaan.getId());

        // 2. Jika belum ada (null), mulai dari 1. Jika ada, tambah 1.
        int nextNomor = (lastNomor == null) ? 1 : lastNomor + 1;

        // 3. Generate kode_cabang (Contoh: 01001, atau 123401 jika id perusahaan > 3 digit)
        String generatedCode = CabangCodeUtil.generateKodeCabang(perusahaan.getId(), nextNomor);

        if (cabangRepository.existsByKodeCabang(generatedCode)) {
            throw new BusinessException("Kode cabang sudah terdaftar: " + generatedCode);
        }

        Cabang cabang = Cabang.builder()
                .kodeCabang(generatedCode)
                .namaCabang(request.getNamaCabang())
                .alamat(request.getAlamat())
                .telepon(request.getTelepon())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .radiusMeter(request.getRadiusMeter())
                .perusahaan(perusahaan)
                .nomorUrut(nextNomor)
                .status("1")
                .createdAt(LocalDateTime.now())
                .build();

        Cabang savedCabang = cabangRepository.save(cabang);

        return convertToResponse(savedCabang);
    }

    public CabangResponse updateCabangAsync(Long id, CreateCabangRequest request, Long currentUserId) {
        if (currentUserId == null)
            throw new BusinessException("User ID not found");

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        // Pakai finder tanpa filter status agar cabang non-aktif (status '0')
        // tetap bisa diupdate/di-reaktivasi (kirim status '1' di payload).
        Cabang existingCabang = cabangRepository.findByIdAndPerusahaanIdAnyStatus(id, perusahaan.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        existingCabang.setNamaCabang(request.getNamaCabang());
        existingCabang.setAlamat(request.getAlamat());
        existingCabang.setTelepon(request.getTelepon());
        existingCabang.setLatitude(request.getLatitude());
        existingCabang.setLongitude(request.getLongitude());
        existingCabang.setRadiusMeter(request.getRadiusMeter());
        if (request.getStatus() != null && !request.getStatus().trim().isEmpty()) {
            existingCabang.setStatus(request.getStatus().trim());
        }

        Cabang updatedCabang = cabangRepository.save(existingCabang);
        return convertToResponse(updatedCabang);
    }

    public Boolean deleteCabangAsync(Long id, Long currentUserId) {
        if (currentUserId == null)
            throw new BusinessException("User ID not found");

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        Cabang existingCabang = cabangRepository.findByIdAndPerusahaanId(id, perusahaan.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        existingCabang.setStatus("0");
        cabangRepository.save(existingCabang);
        return true;
    }

    public List<CabangResponse> searchCabangAsync(String keyword, Long currentUserId) {
        if (currentUserId == null)
            throw new BusinessException("User ID not found");

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        List<Cabang> cabangList;
        if (keyword != null && !keyword.trim().isEmpty()) {
            cabangList = cabangRepository.searchByPerusahaanIdAndKeyword(perusahaan.getId(), keyword.trim());
        } else {
            cabangList = cabangRepository.findByPerusahaanId(perusahaan.getId());
        }

        return cabangList.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /** SuperAdmin: ambil semua cabang milik satu perusahaan tanpa scope tenant JWT. */
    public List<CabangResponse> getCabangByPerusahaanId(Long perusahaanId) {
        return cabangRepository.findByPerusahaanId(perusahaanId).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
}
