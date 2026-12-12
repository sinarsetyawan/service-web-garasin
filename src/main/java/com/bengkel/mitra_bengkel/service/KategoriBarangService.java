package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kategori_barang.CreateKategoriBarangRequest;
import com.bengkel.mitra_bengkel.dto.kategori_barang.KategoriBarangResponse;
import com.bengkel.mitra_bengkel.dto.kategori_barang.UpdateKategoriBarangRequest;
import com.bengkel.mitra_bengkel.entity.KategoriBarang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.KategoriBarangRepository;
import com.bengkel.mitra_bengkel.repository.BarangRepository;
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
public class KategoriBarangService {

    private static final Logger log = LoggerFactory.getLogger(KategoriBarangService.class);
    private final KategoriBarangRepository kategoriBarangRepository;
    private final BarangRepository barangRepository;

    public PaginationResponse<KategoriBarangResponse> getAllKategoriBarangWithPagination(int page, int perPage,
            String search, String status, Long perusahaanId) {
        log.info("Mengambil kategori barang pagination - page: {}, perPage: {}, search: {}, status: {}", page, perPage,
                search, status);

        if (status != null && status.trim().isEmpty()) {
            status = null;
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("id").descending());
        Page<KategoriBarang> kategoriPage;

        if (search != null && !search.trim().isEmpty()) {
            kategoriPage = kategoriBarangRepository.searchByKeywordAndTenantAndStatus(search, perusahaanId, status,
                    pageable);
        } else {
            kategoriPage = kategoriBarangRepository.findAllByPerusahaanIdAndStatus(perusahaanId, status, pageable);
        }

        List<KategoriBarangResponse> data = kategoriPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<KategoriBarangResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(kategoriPage.getTotalElements())
                .totalPages(kategoriPage.getTotalPages())
                .hasNext(kategoriPage.hasNext())
                .hasPrevious(kategoriPage.hasPrevious())
                .build();
    }

    public KategoriBarangResponse saveKategoriBarang(CreateKategoriBarangRequest request, Long perusahaanId) {
        log.info("Menyimpan kategori barang baru: {}", request.getNama());

        KategoriBarang kategori = new KategoriBarang();
        kategori.setNama(request.getNama());

        if (request.getStatus() != null) {
            kategori.setStatus(request.getStatus());
        } else {
            kategori.setStatus("1");
        }

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        kategori.setPerusahaan(perusahaan);

        KategoriBarang saved = kategoriBarangRepository.save(kategori);
        return mapToResponse(saved);
    }

    public KategoriBarangResponse updateKategoriBarang(Long id, UpdateKategoriBarangRequest request,
            Long perusahaanId) {
        log.info("Mengupdate kategori barang ID: {}", id);

        KategoriBarang kategori = kategoriBarangRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori barang tidak ditemukan"));

        kategori.setNama(request.getNama());

        if (request.getStatus() != null) {
            kategori.setStatus(request.getStatus());
        }

        KategoriBarang updated = kategoriBarangRepository.save(kategori);
        return mapToResponse(updated);
    }

    public Boolean deleteKategoriBarang(Long id, Long perusahaanId) {
        log.info("Menghapus kategori barang ID: {}", id);

        KategoriBarang kategori = kategoriBarangRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori barang tidak ditemukan"));

        boolean isUsedInBarang = barangRepository.existsByKategori_Id(id);

        if (isUsedInBarang) {
            kategori.setStatus("0");
            kategoriBarangRepository.save(kategori);
            log.info("Kategori barang ID: {} di soft-delete karena masih digunakan pada data Barang", id);
        } else {
            kategoriBarangRepository.delete(kategori);
            log.info("Kategori barang ID: {} berhasil di hard-delete", id);
        }

        return true;
    }

    private KategoriBarangResponse mapToResponse(KategoriBarang kategori) {
        return KategoriBarangResponse.builder()
                .id(kategori.getId())
                .nama(kategori.getNama())
                .status(kategori.getStatus())
                .createdAt(kategori.getCreatedAt())
                .updatedAt(kategori.getUpdatedAt())
                .build();
    }
}
