package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.layanan.CreateLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.LayananCabangResponse;
import com.bengkel.mitra_bengkel.dto.layanan.LayananResponse;
import com.bengkel.mitra_bengkel.dto.layanan.UpdateLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.UpdateMasterLayananRequest;
import com.bengkel.mitra_bengkel.dto.layanan.UpsertLayananCabangRequest;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Layanan;
import com.bengkel.mitra_bengkel.entity.LayananCabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.TransaksiLayanan;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.LayananCabangRepository;
import com.bengkel.mitra_bengkel.repository.LayananRepository;
import com.bengkel.mitra_bengkel.repository.TransaksiLayananRepository;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class LayananService {

    private static final Logger log = LoggerFactory.getLogger(LayananService.class);
    private final LayananRepository layananRepository;
    private final LayananCabangRepository layananCabangRepository;
    private final TransaksiLayananRepository transaksiLayananRepository;
    private final LayananCabangService layananCabangService;
    private final NomorTransaksiService nomorTransaksiService;
    private final CabangRepository cabangRepository;

    public PaginationResponse<LayananResponse> getAllLayananWithPagination(int page, int perPage,
            String search, String status, Long perusahaanId, Long cabangId) {
        log.info("Mengambil layanan cabang - page: {}, perPage: {}, search: {}, status: {}", page, perPage,
                search, status);

        String statusCabang = normalizeCabangStatus(status);
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("createdAt").descending());
        Page<Layanan> layananPage;

        if (search != null && !search.trim().isEmpty()) {
            layananPage = layananRepository.searchByKeywordAndTenantAndCabangAndStatus(search.trim(), perusahaanId,
                    cabangId, statusCabang, pageable);
        } else {
            layananPage = layananRepository.findAllByPerusahaanIdAndCabangIdAndStatus(perusahaanId, cabangId,
                    statusCabang, pageable);
        }

        return buildPaginationResponse(layananPage, page, perPage, cabangId);
    }

    public PaginationResponse<LayananResponse> getAllMasterLayananWithPagination(int page, int perPage,
            String search, String status, Long perusahaanId, Long cabangId) {
        log.info("Mengambil master layanan - page: {}, perPage: {}, search: {}, status: {}", page, perPage,
                search, status);

        if (status != null && status.trim().isEmpty()) {
            status = null;
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("createdAt").descending());
        Page<Layanan> layananPage;

        if (search != null && !search.trim().isEmpty()) {
            layananPage = layananRepository.searchMasterByKeywordAndPerusahaanIdAndStatus(search.trim(), perusahaanId,
                    status, pageable);
        } else {
            layananPage = layananRepository.findAllMasterByPerusahaanIdAndStatus(perusahaanId, status, pageable);
        }

        return buildPaginationResponse(layananPage, page, perPage, cabangId);
    }

    public LayananResponse saveLayanan(CreateLayananRequest request, Long perusahaanId, Long cabangId) {
        log.info("Menyimpan layanan baru dengan nama: {}", request.getNamaLayanan());

        Cabang cabangEntity = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        String generatedKode = nomorTransaksiService.generateKode(
                perusahaanId, cabangId, "SV", cabangEntity.getKodeCabang());

        Layanan layanan = new Layanan();
        layanan.setKodeLayanan(generatedKode);
        layanan.setNamaLayanan(request.getNamaLayanan());
        layanan.setDurasi(request.getDurasi());
        layanan.setHargaLayanan(request.getHargaLayanan());
        layanan.setStatusLayanan(request.getStatusLayanan() != null ? request.getStatusLayanan() : "1");
        layanan.setCreatedBy(JwtContext.getCurrentUserId());

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        layanan.setPerusahaan(perusahaan);

        Layanan savedLayanan = layananRepository.save(layanan);

        LayananCabang lc = layananCabangService.getOrCreate(savedLayanan, cabangId, perusahaanId);
        applyCabangOverrides(lc, request.getNamaOverride(), request.getHargaLayananOverride(),
                request.getDurasiOverride());
        lc.setStatus("1".equals(savedLayanan.getStatusLayanan()) ? "AKTIF" : "NON_AKTIF");
        layananCabangRepository.save(lc);

        log.info("Berhasil menyimpan layanan dengan ID: {} kode: {}", savedLayanan.getId(),
                savedLayanan.getKodeLayanan());
        return mapToResponse(savedLayanan, lc);
    }

    public LayananResponse updateLayanan(Long id, UpdateLayananRequest request, Long perusahaanId, Long cabangId) {
        log.info("Mengupdate layanan dengan ID: {}", id);

        Layanan layanan = layananRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));

        layanan.setNamaLayanan(request.getNamaLayanan());
        layanan.setDurasi(request.getDurasi());
        layanan.setHargaLayanan(request.getHargaLayanan());
        if (request.getStatusLayanan() != null) {
            layanan.setStatusLayanan(request.getStatusLayanan());
        }
        layanan.setUpdatedBy(JwtContext.getCurrentUserId());

        Layanan updatedLayanan = layananRepository.save(layanan);

        LayananCabang lc = layananCabangService.getOrCreate(updatedLayanan, cabangId, perusahaanId);
        applyCabangOverrides(lc, request.getNamaOverride(), request.getHargaLayananOverride(),
                request.getDurasiOverride());
        if (request.getIsPublish() != null) {
            lc.setIsPublish(request.getIsPublish());
        }
        layananCabangRepository.save(lc);

        log.info("Berhasil mengupdate layanan dengan ID: {}", id);
        return mapToResponse(updatedLayanan, lc);
    }

    public LayananResponse updateMasterLayanan(Long id, UpdateMasterLayananRequest request, Long perusahaanId,
            Long cabangId) {
        log.info("Mengupdate MASTER layanan dengan ID: {}", id);

        Layanan layanan = layananRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));

        layanan.setNamaLayanan(request.getNamaLayanan());
        layanan.setDurasi(request.getDurasi());
        layanan.setHargaLayanan(request.getHargaLayanan());
        if (request.getStatusLayanan() != null) {
            layanan.setStatusLayanan(request.getStatusLayanan());
        }
        layanan.setUpdatedBy(JwtContext.getCurrentUserId());

        Layanan updated = layananRepository.save(layanan);
        LayananCabang lc = layananCabangRepository.findByLayananIdAndCabangId(id, cabangId).orElse(null);
        log.info("Berhasil mengupdate MASTER layanan dengan ID: {}", id);
        return mapToResponse(updated, lc);
    }

    public Boolean deleteLayanan(Long id, Long perusahaanId, Long cabangId) {
        log.info("Menonaktifkan layanan ID: {} di cabang {}", id, cabangId);

        layananRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));

        layananCabangRepository.findByLayananIdAndCabangId(id, cabangId).ifPresent(lc -> {
            lc.setStatus("NON_AKTIF");
            layananCabangRepository.save(lc);
        });
        return true;
    }

    public Layanan activateLayananInCabang(Long id, Long perusahaanId, Long cabangId) {
        log.info("Mengaktifkan layanan ID: {} di cabang {}", id, cabangId);
        Layanan layanan = layananRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));

        LayananCabang lc = layananCabangService.getOrCreate(layanan, cabangId, perusahaanId);
        lc.setStatus("AKTIF");
        layananCabangRepository.save(lc);
        return layanan;
    }

    public List<LayananCabangResponse> getLayananPerCabang(Long layananId, Long perusahaanId) {
        layananRepository.findByIdAndPerusahaanId(layananId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));
        return layananCabangRepository.findByLayananId(layananId).stream()
                .map(this::toLayananCabangResponse)
                .collect(Collectors.toList());
    }

    public LayananCabangResponse upsertLayananCabang(Long layananId, UpsertLayananCabangRequest request,
            Long perusahaanId) {
        Layanan layanan = layananRepository.findByIdAndPerusahaanId(layananId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));

        Long targetCabangId = request.getCabangId();
        enforceOwnCabang(targetCabangId);

        Cabang cabang = cabangRepository.findById(targetCabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        if (cabang.getPerusahaan() == null || !perusahaanId.equals(cabang.getPerusahaan().getId())) {
            throw new IllegalArgumentException("Cabang tidak berada di perusahaan ini");
        }

        LayananCabang lc = layananCabangService.getOrCreate(layanan, targetCabangId, perusahaanId);
        applyCabangOverrides(lc, request.getNamaOverride(), request.getHargaLayananOverride(),
                request.getDurasiOverride());
        lc.setStatus(request.getStatus() != null ? request.getStatus() : "AKTIF");
        if (request.getIsPublish() != null) {
            lc.setIsPublish(request.getIsPublish());
        }
        layananCabangRepository.save(lc);

        return toLayananCabangResponse(
                layananCabangRepository.findByLayananIdAndCabangId(layananId, targetCabangId).orElse(lc));
    }

    public void deleteLayananCabang(Long layananId, Long cabangId, Long perusahaanId) {
        enforceOwnCabang(cabangId);
        layananRepository.findByIdAndPerusahaanId(layananId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Layanan tidak ditemukan"));
        layananCabangRepository.findByLayananIdAndCabangId(layananId, cabangId).ifPresent(lc -> {
            lc.setStatus("NON_AKTIF");
            layananCabangRepository.save(lc);
        });
    }

    public LayananResponse buildResponse(Layanan layanan, Long cabangId) {
        LayananCabang lc = layananCabangRepository.findByLayananIdAndCabangId(layanan.getId(), cabangId).orElse(null);
        return mapToResponse(layanan, lc);
    }

    public LayananResponse promoteFromTransaksiLayanan(Long transaksiLayananId, Long perusahaanId, Long cabangId) {
        log.info("Menjadikan transaksi_layanan ID: {} sebagai master layanan", transaksiLayananId);

        TransaksiLayanan tl = transaksiLayananRepository.findById(transaksiLayananId)
                .orElseThrow(() -> new ResourceNotFoundException("Baris layanan tidak ditemukan"));

        if (tl.getPerusahaan() == null || !perusahaanId.equals(tl.getPerusahaan().getId())) {
            throw new ResourceNotFoundException("Baris layanan tidak ditemukan");
        }
        if (tl.getLayanan() != null) {
            throw new BusinessException("Baris ini sudah tertaut ke master layanan");
        }

        String nama = tl.getNamaLayananSnapshot();
        if (nama == null || nama.trim().isEmpty()) {
            throw new BusinessException("Nama layanan kosong, tidak bisa dijadikan master");
        }
        if (layananRepository.existsByNamaLayananIgnoreCaseAndPerusahaanId(nama.trim(), perusahaanId)) {
            throw new BusinessException("Layanan dengan nama ini sudah ada");
        }

        Long effectiveCabangId = tl.getCabang() != null ? tl.getCabang().getId() : cabangId;

        Cabang cabangEntity = cabangRepository.findById(effectiveCabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
        String generatedKode = nomorTransaksiService.generateKode(
                perusahaanId, effectiveCabangId, "SV", cabangEntity.getKodeCabang());

        Layanan layanan = new Layanan();
        layanan.setKodeLayanan(generatedKode);
        layanan.setNamaLayanan(nama.trim());
        layanan.setDurasi(tl.getDurasiLayananSnapshot() != null ? tl.getDurasiLayananSnapshot() : 0);
        layanan.setHargaLayanan(
                tl.getHargaLayananSnapshot() != null ? tl.getHargaLayananSnapshot() : BigDecimal.ZERO);
        layanan.setStatusLayanan("1");
        layanan.setCreatedBy(JwtContext.getCurrentUserId());

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        layanan.setPerusahaan(perusahaan);

        Layanan saved = layananRepository.save(layanan);

        LayananCabang lc = layananCabangService.getOrCreate(saved, effectiveCabangId, perusahaanId);
        lc.setStatus("AKTIF");
        layananCabangRepository.save(lc);

        log.info("Master layanan dibuat dari transaksi_layanan, ID layanan: {}", saved.getId());
        return mapToResponse(saved, lc);
    }

    private PaginationResponse<LayananResponse> buildPaginationResponse(Page<Layanan> layananPage, int page,
            int perPage, Long cabangId) {
        List<Long> layananIds = layananPage.getContent().stream()
                .map(Layanan::getId)
                .collect(Collectors.toList());
        Map<Long, LayananCabang> cabangMap = loadCabangMap(layananIds, cabangId);

        List<LayananResponse> data = layananPage.getContent().stream()
                .map(l -> mapToResponse(l, cabangMap.get(l.getId())))
                .collect(Collectors.toList());

        return PaginationResponse.<LayananResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(layananPage.getTotalElements())
                .totalPages(layananPage.getTotalPages())
                .hasNext(layananPage.hasNext())
                .hasPrevious(layananPage.hasPrevious())
                .build();
    }

    private Map<Long, LayananCabang> loadCabangMap(Collection<Long> layananIds, Long cabangId) {
        if (layananIds == null || layananIds.isEmpty() || cabangId == null) {
            return Collections.emptyMap();
        }
        return layananCabangRepository.findByLayananIdInAndCabangId(layananIds, cabangId).stream()
                .collect(Collectors.toMap(lc -> lc.getLayanan().getId(), lc -> lc, (a, b) -> a));
    }

    private LayananResponse mapToResponse(Layanan layanan, LayananCabang lc) {
        String namaOverride = lc != null && lc.getNamaOverride() != null && !lc.getNamaOverride().isBlank()
                ? lc.getNamaOverride() : null;
        String namaEfektif = namaOverride != null ? namaOverride : layanan.getNamaLayanan();

        BigDecimal hargaOverride = lc != null ? lc.getHargaLayananOverride() : null;
        BigDecimal hargaEfektif = hargaOverride != null ? hargaOverride : layanan.getHargaLayanan();

        Integer durasiOverride = lc != null ? lc.getDurasiOverride() : null;
        Integer durasiEfektif = durasiOverride != null ? durasiOverride
                : (layanan.getDurasi() != null ? layanan.getDurasi() : 0);

        return LayananResponse.builder()
                .id(layanan.getId())
                .kodeLayanan(layanan.getKodeLayanan())
                .namaLayanan(namaEfektif)
                .namaLayananMaster(layanan.getNamaLayanan())
                .namaOverride(namaOverride)
                .durasi(durasiEfektif)
                .durasiMaster(layanan.getDurasi())
                .durasiOverride(durasiOverride)
                .hargaLayanan(hargaEfektif)
                .hargaLayananMaster(layanan.getHargaLayanan())
                .hargaLayananOverride(hargaOverride)
                .statusLayanan(layanan.getStatusLayanan())
                .statusCabang(lc != null ? lc.getStatus() : null)
                .aktifDiCabangIni(lc != null && "AKTIF".equals(lc.getStatus()))
                .isPublish(lc != null && Boolean.TRUE.equals(lc.getIsPublish()))
                .createdAt(layanan.getCreatedAt())
                .updatedAt(layanan.getUpdatedAt())
                .build();
    }

    private LayananCabangResponse toLayananCabangResponse(LayananCabang lc) {
        return LayananCabangResponse.builder()
                .cabangId(lc.getCabang() != null ? lc.getCabang().getId() : null)
                .namaCabang(lc.getCabang() != null ? lc.getCabang().getNamaCabang() : null)
                .kodeCabang(lc.getCabang() != null ? lc.getCabang().getKodeCabang() : null)
                .namaOverride(lc.getNamaOverride())
                .hargaLayananOverride(lc.getHargaLayananOverride())
                .durasiOverride(lc.getDurasiOverride())
                .status(lc.getStatus())
                .isPublish(lc.getIsPublish())
                .build();
    }

    private void applyCabangOverrides(LayananCabang lc, String namaOverride, BigDecimal hargaOverride,
            Integer durasiOverride) {
        String nama = namaOverride != null ? namaOverride.trim() : null;
        lc.setNamaOverride(nama != null && !nama.isEmpty() ? nama : null);
        lc.setHargaLayananOverride(hargaOverride);
        lc.setDurasiOverride(durasiOverride);
    }

    /** Map status legacy "0"/"1" ke status cabang AKTIF/NON_AKTIF. */
    private String normalizeCabangStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return null;
        }
        if ("1".equals(status)) {
            return "AKTIF";
        }
        if ("0".equals(status)) {
            return "NON_AKTIF";
        }
        return status;
    }

    private void enforceOwnCabang(Long targetCabangId) {
        Long caller = JwtContext.getCurrentCabangId();
        if (caller != null && !caller.equals(targetCabangId)) {
            throw new IllegalArgumentException("Anda hanya dapat mengelola layanan cabang Anda sendiri");
        }
    }
}
