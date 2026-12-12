package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.loket.CreateLoketRequest;
import com.bengkel.mitra_bengkel.dto.loket.LoketResponse;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Loket;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.LoketRepository;
import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class LoketService {

    private static final Logger log = LoggerFactory.getLogger(LoketService.class);

    private final LoketRepository loketRepository;
    private final CabangRepository cabangRepository;
    private final TenantResolver tenantResolver;

    @Transactional(readOnly = true)
    public PaginationResponse<LoketResponse> getAllLoket(int page, int size, String search, Long cabangId,
            String status) {
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        int zeroBasedPage = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(zeroBasedPage, PaginationUtil.clampLimit(size),
                Sort.by(Sort.Direction.ASC, "cabang.id").and(Sort.by(Sort.Direction.ASC, "nomorLoket")));

        String searchFilter = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        String statusFilter = (status != null && !status.trim().isEmpty()) ? status.trim() : null;

        Page<Loket> loketPage = (searchFilter != null)
                ? loketRepository.findAllByPerusahaanIdWithSearch(
                        perusahaan.getId(), cabangId, searchFilter, statusFilter, pageable)
                : loketRepository.findAllByPerusahaanIdWithOptionalFilter(
                        perusahaan.getId(), cabangId, statusFilter, pageable);

        List<LoketResponse> data = loketPage.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<LoketResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(size)
                .totalPages(loketPage.getTotalPages())
                .total(loketPage.getTotalElements())
                .totalItems(loketPage.getTotalElements())
                .hasNext(loketPage.hasNext())
                .hasPrevious(loketPage.hasPrevious())
                .build();
    }

    @Transactional(readOnly = true)
    public LoketResponse getLoketById(Long id) {
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        return loketRepository.findByIdAndPerusahaanId(id, perusahaan.getId())
                .map(this::convertToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Loket tidak ditemukan"));
    }

    @Transactional(readOnly = true)
    public List<LoketResponse> listAktifByCabang(Long cabangId) {
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        return loketRepository.findAktifByCabang(cabangId, perusahaan.getId()).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public LoketResponse createLoket(CreateLoketRequest request, Long currentUserId) {
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Cabang cabang = resolveCabang(request.getCabangId(), perusahaan.getId());

        if (loketRepository.existsByCabang_IdAndNomorLoket(cabang.getId(), request.getNomorLoket())) {
            throw new BusinessException("Nomor loket " + request.getNomorLoket()
                    + " sudah ada untuk cabang ini");
        }

        Loket loket = Loket.builder()
                .nomorLoket(request.getNomorLoket())
                .cabang(cabang)
                .perusahaan(perusahaan)
                .status(request.getStatus() != null ? request.getStatus() : "1")
                .createdBy(currentUserId)
                .updatedBy(currentUserId)
                .build();

        loketRepository.save(loket);
        log.info("Loket dibuat: nomorLoket={}, cabangId={}", request.getNomorLoket(), cabang.getId());
        return convertToResponse(loket);
    }

    public LoketResponse updateLoket(Long id, CreateLoketRequest request, Long currentUserId) {
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Loket loket = loketRepository.findByIdAndPerusahaanId(id, perusahaan.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Loket tidak ditemukan"));

        Cabang cabang = resolveCabang(request.getCabangId(), perusahaan.getId());

        if (loketRepository.existsByCabang_IdAndNomorLoketAndIdNot(cabang.getId(), request.getNomorLoket(), id)) {
            throw new BusinessException("Nomor loket " + request.getNomorLoket()
                    + " sudah ada untuk cabang ini");
        }

        loket.setNomorLoket(request.getNomorLoket());
        loket.setCabang(cabang);
        if (request.getStatus() != null) {
            loket.setStatus(request.getStatus());
        }
        loket.setUpdatedBy(currentUserId);

        loketRepository.save(loket);
        return convertToResponse(loket);
    }

    public Boolean deleteLoket(Long id, Long currentUserId) {
        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Loket loket = loketRepository.findByIdAndPerusahaanId(id, perusahaan.getId())
                .orElse(null);
        if (loket == null) {
            return false;
        }
        loket.setStatus("0");
        loket.setUpdatedBy(currentUserId);
        loketRepository.save(loket);
        return true;
    }

    private Cabang resolveCabang(Long cabangId, Long perusahaanId) {
        return cabangRepository.findByIdAndPerusahaanId(cabangId, perusahaanId)
                .orElseThrow(() -> new BusinessException("Cabang tidak ditemukan untuk perusahaan ini"));
    }

    private LoketResponse convertToResponse(Loket loket) {
        Cabang cabang = loket.getCabang();
        return LoketResponse.builder()
                .id(loket.getId())
                .nomorLoket(loket.getNomorLoket())
                .cabangId(cabang != null ? cabang.getId() : null)
                .namaCabang(cabang != null ? cabang.getNamaCabang() : null)
                .kodeCabang(cabang != null ? cabang.getKodeCabang() : null)
                .status(loket.getStatus())
                .createdAt(loket.getCreatedAt())
                .build();
    }
}
