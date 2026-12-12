package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.DaftarKendaraanResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.CreateDaftarKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.daftar_kendaraan.UpdateDaftarKendaraanRequest;
import com.bengkel.mitra_bengkel.entity.DaftarKendaraan;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.DaftarKendaraanRepository;
import com.bengkel.mitra_bengkel.repository.KendaraanRepository;
import com.bengkel.mitra_bengkel.repository.TransaksiRepository;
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
public class DaftarKendaraanService {

    private static final Logger log = LoggerFactory.getLogger(DaftarKendaraanService.class);
    private final DaftarKendaraanRepository daftarKendaraanRepository;
    private final KendaraanRepository kendaraanRepository;
    private final TransaksiRepository transaksiRepository;
    private final TenantResolver tenantResolver;

    public List<DaftarKendaraanResponse> getDaftarKendaraanByPerusahaan(Long currentUserId) {
        log.info("Mengambil daftar kendaraan untuk user ID: {}", currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();

        List<DaftarKendaraan> list = daftarKendaraanRepository.findByPerusahaanId(perusahaanId);

        return list.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public PaginationResponse<DaftarKendaraanResponse> getAllDaftarKendaraanWithPagination(
            int page, int perPage, String search, String status, Long perusahaanId) {
        log.info("Mengambil daftar kendaraan pagination - page: {}, perPage: {}, search: {}, status: {}, perusahaanId: {}",
                page, perPage, search, status, perusahaanId);

        String statusFilter = (status != null && !status.trim().isEmpty()) ? status.trim() : null;
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("id").descending());
        Page<DaftarKendaraan> kendaraanPage;

        if (search != null && !search.trim().isEmpty()) {
            kendaraanPage = daftarKendaraanRepository.searchByKeywordAndTenant(search, perusahaanId, statusFilter, pageable);
        } else {
            kendaraanPage = daftarKendaraanRepository.findAllByPerusahaanId(perusahaanId, statusFilter, pageable);
        }

        List<DaftarKendaraanResponse> data = kendaraanPage.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<DaftarKendaraanResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(kendaraanPage.getTotalElements())
                .totalPages(kendaraanPage.getTotalPages())
                .hasNext(kendaraanPage.hasNext())
                .hasPrevious(kendaraanPage.hasPrevious())
                .build();
    }

    public DaftarKendaraanResponse saveDaftarKendaraan(CreateDaftarKendaraanRequest request, Long perusahaanId) {
        log.info("Menambah daftar kendaraan baru untuk perusahaan ID: {}", perusahaanId);

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        DaftarKendaraan kendaraan = DaftarKendaraan.builder()
                .merk(request.getMerk())
                .tipe(request.getTipe())
                .status("1")
                .perusahaan(perusahaan)
                .build();

        DaftarKendaraan saved = daftarKendaraanRepository.save(kendaraan);
        log.info("Daftar kendaraan berhasil ditambahkan dengan ID: {}", saved.getId());
        return toResponse(saved);
    }

    public DaftarKendaraanResponse updateDaftarKendaraan(Long id, UpdateDaftarKendaraanRequest request, Long perusahaanId) {
        log.info("Mengupdate daftar kendaraan ID: {} untuk perusahaan ID: {}", id, perusahaanId);

        DaftarKendaraan kendaraan = daftarKendaraanRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Daftar kendaraan tidak ditemukan"));

        kendaraan.setMerk(request.getMerk());
        kendaraan.setTipe(request.getTipe());

        DaftarKendaraan updated = daftarKendaraanRepository.save(kendaraan);
        log.info("Daftar kendaraan ID: {} berhasil diupdate", id);
        return toResponse(updated);
    }

    @Transactional
    public String deleteDaftarKendaraan(Long id, Long perusahaanId) {
        log.info("Menghapus daftar kendaraan ID: {} untuk perusahaan ID: {}", id, perusahaanId);

        DaftarKendaraan kendaraan = daftarKendaraanRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Daftar kendaraan tidak ditemukan"));

        long transaksiCount = transaksiRepository.countByDaftarKendaraanId(id, perusahaanId);

        if (transaksiCount > 0) {
            kendaraan.setStatus("0");
            daftarKendaraanRepository.save(kendaraan);
            log.info("Daftar kendaraan ID: {} dinonaktifkan karena sudah memiliki {} transaksi", id, transaksiCount);
            return "Daftar kendaraan dinonaktifkan karena sudah digunakan dalam transaksi";
        }

        kendaraanRepository.clearDaftarKendaraanReference(id);
        daftarKendaraanRepository.delete(kendaraan);
        log.info("Daftar kendaraan ID: {} berhasil dihapus permanen", id);
        return "Berhasil menghapus daftar kendaraan";
    }

    private DaftarKendaraanResponse toResponse(DaftarKendaraan d) {
        return DaftarKendaraanResponse.builder()
                .id(d.getId())
                .merk(d.getMerk())
                .tipe(d.getTipe())
                .status(d.getStatus())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
