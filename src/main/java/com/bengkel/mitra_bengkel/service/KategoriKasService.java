package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kas.CreateKategoriKasRequest;
import com.bengkel.mitra_bengkel.dto.kas.KategoriKasResponse;
import com.bengkel.mitra_bengkel.dto.kas.UpdateKategoriKasRequest;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.KategoriKas;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.KategoriKasRepository;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.PaginationUtil;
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
public class KategoriKasService {

    private static final Logger log = LoggerFactory.getLogger(KategoriKasService.class);
    private final KategoriKasRepository kategoriKasRepository;

    public PaginationResponse<KategoriKasResponse> getAll(int page, int perPage, String search, String status,
            String arah, String sumber, Long perusahaanId) {
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("createdAt").descending());
        String s = (search != null && !search.isBlank()) ? search : null;
        String st = (status != null && !status.isBlank()) ? status : null;
        String ar = (arah != null && !arah.isBlank()) ? arah : null;
        String sb = (sumber != null && !sumber.isBlank()) ? sumber : null;

        Page<KategoriKas> result = kategoriKasRepository.findAllByFilter(perusahaanId, st, ar, sb, s, pageable);
        List<KategoriKasResponse> data = result.getContent().stream().map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<KategoriKasResponse>builder()
                .data(data).currentPage(page).perPage(perPage)
                .totalItems(result.getTotalElements()).totalPages(result.getTotalPages())
                .hasNext(result.hasNext()).hasPrevious(result.hasPrevious())
                .build();
    }

    public List<KategoriKasResponse> getAktif(Long perusahaanId, String arah, String sumber) {
        String ar = (arah != null && !arah.isBlank()) ? arah : null;
        String sb = (sumber != null && !sumber.isBlank()) ? sumber : null;
        return kategoriKasRepository.findAktifByPerusahaan(perusahaanId, ar, sb).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    public KategoriKasResponse create(CreateKategoriKasRequest req, Long perusahaanId, Long cabangId) {
        if (!KasConstant.Arah.VALID.contains(req.getArah())) {
            throw new BusinessException("Arah harus MASUK atau KELUAR");
        }
        if (kategoriKasRepository.existsByPerusahaanIdAndKode(perusahaanId, req.getKode())) {
            throw new BusinessException("Kode kategori sudah digunakan: " + req.getKode());
        }
        // Kategori buatan user selalu MANUAL (kategori OTOMATIS hanya dari seed sistem).
        KategoriKas kat = KategoriKas.builder()
                .kode(req.getKode())
                .nama(req.getNama())
                .arah(req.getArah())
                .sumber(KasConstant.Sumber.MANUAL)
                .isSistem(false)
                .isAktif(req.getIsAktif() != null ? req.getIsAktif() : true)
                .status("1")
                .createdBy(JwtContext.getCurrentUserId())
                .build();
        setTenant(kat, perusahaanId, cabangId);

        return mapToResponse(kategoriKasRepository.save(kat));
    }

    public KategoriKasResponse update(UpdateKategoriKasRequest req, Long perusahaanId) {
        KategoriKas kat = kategoriKasRepository.findByIdAndPerusahaanId(req.getId(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori kas tidak ditemukan"));
        if (Boolean.TRUE.equals(kat.getIsSistem())) {
            throw new BusinessException("Kategori sistem tidak bisa diubah");
        }

        if (req.getKode() != null && !req.getKode().equals(kat.getKode())) {
            if (kategoriKasRepository.existsByPerusahaanIdAndKode(perusahaanId, req.getKode())) {
                throw new BusinessException("Kode kategori sudah digunakan: " + req.getKode());
            }
            kat.setKode(req.getKode());
        }
        if (req.getNama() != null) kat.setNama(req.getNama());
        if (req.getArah() != null) {
            if (!KasConstant.Arah.VALID.contains(req.getArah())) {
                throw new BusinessException("Arah harus MASUK atau KELUAR");
            }
            kat.setArah(req.getArah());
        }
        if (req.getIsAktif() != null) kat.setIsAktif(req.getIsAktif());
        if (req.getStatus() != null) kat.setStatus(req.getStatus());
        kat.setUpdatedBy(JwtContext.getCurrentUserId());

        return mapToResponse(kategoriKasRepository.save(kat));
    }

    public Boolean delete(Long id, Long perusahaanId) {
        KategoriKas kat = kategoriKasRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori kas tidak ditemukan"));
        if (Boolean.TRUE.equals(kat.getIsSistem())) {
            throw new BusinessException("Kategori sistem tidak bisa dihapus");
        }
        kat.setStatus("0");
        kat.setIsAktif(false);
        kat.setUpdatedBy(JwtContext.getCurrentUserId());
        kategoriKasRepository.save(kat);
        log.info("Kategori kas {} di-nonaktifkan (soft-delete)", id);
        return true;
    }

    private void setTenant(KategoriKas kat, Long perusahaanId, Long cabangId) {
        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        kat.setPerusahaan(perusahaan);
        if (cabangId != null) {
            Cabang cabang = new Cabang();
            cabang.setId(cabangId);
            kat.setCabang(cabang);
        }
    }

    private KategoriKasResponse mapToResponse(KategoriKas k) {
        return KategoriKasResponse.builder()
                .id(k.getId()).kode(k.getKode()).nama(k.getNama()).arah(k.getArah()).sumber(k.getSumber())
                .isSistem(k.getIsSistem()).isAktif(k.getIsAktif()).status(k.getStatus())
                .createdAt(k.getCreatedAt()).updatedAt(k.getUpdatedAt())
                .build();
    }
}
