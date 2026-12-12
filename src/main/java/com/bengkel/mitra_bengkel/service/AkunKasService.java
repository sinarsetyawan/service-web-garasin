package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kas.AkunKasResponse;
import com.bengkel.mitra_bengkel.dto.kas.CreateAkunKasRequest;
import com.bengkel.mitra_bengkel.dto.kas.UpdateAkunKasRequest;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.AkunKasRepository;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AkunKasService {

    private static final Logger log = LoggerFactory.getLogger(AkunKasService.class);
    private final AkunKasRepository akunKasRepository;

    public PaginationResponse<AkunKasResponse> getAll(int page, int perPage, String search, String status,
            String tipe, Long perusahaanId) {
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("createdAt").descending());
        String s = (search != null && !search.isBlank()) ? search : null;
        String st = (status != null && !status.isBlank()) ? status : null;
        String tp = (tipe != null && !tipe.isBlank()) ? tipe : null;

        Page<AkunKas> result = akunKasRepository.findAllByFilter(perusahaanId, st, tp, s, pageable);
        List<AkunKasResponse> data = result.getContent().stream().map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<AkunKasResponse>builder()
                .data(data).currentPage(page).perPage(perPage)
                .totalItems(result.getTotalElements()).totalPages(result.getTotalPages())
                .hasNext(result.hasNext()).hasPrevious(result.hasPrevious())
                .build();
    }

    public List<AkunKasResponse> getAktif(Long perusahaanId) {
        return akunKasRepository.findAktifByPerusahaan(perusahaanId).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    public AkunKasResponse create(CreateAkunKasRequest req, Long perusahaanId, Long cabangId) {
        if (!KasConstant.TipeAkun.VALID.contains(req.getTipe())) {
            throw new BusinessException("Tipe akun harus KAS atau BANK");
        }
        if (akunKasRepository.existsByPerusahaanIdAndKode(perusahaanId, req.getKode())) {
            throw new BusinessException("Kode akun sudah digunakan: " + req.getKode());
        }

        AkunKas akun = AkunKas.builder()
                .kode(req.getKode())
                .nama(req.getNama())
                .tipe(req.getTipe())
                .nomorRekening(req.getNomorRekening())
                .atasNama(req.getAtasNama())
                .saldoAwal(req.getSaldoAwal() != null ? req.getSaldoAwal() : BigDecimal.ZERO)
                .saldoBerjalan(req.getSaldoAwal() != null ? req.getSaldoAwal() : BigDecimal.ZERO)
                .isDefault(req.getIsDefault() != null ? req.getIsDefault() : false)
                .isAktif(req.getIsAktif() != null ? req.getIsAktif() : true)
                .status("1")
                .createdBy(JwtContext.getCurrentUserId())
                .build();
        setTenant(akun, perusahaanId, cabangId);

        return mapToResponse(akunKasRepository.save(akun));
    }

    public AkunKasResponse update(UpdateAkunKasRequest req, Long perusahaanId) {
        AkunKas akun = akunKasRepository.findByIdAndPerusahaanId(req.getId(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Akun kas tidak ditemukan"));

        if (req.getKode() != null && !req.getKode().equals(akun.getKode())) {
            if (akunKasRepository.existsByPerusahaanIdAndKode(perusahaanId, req.getKode())) {
                throw new BusinessException("Kode akun sudah digunakan: " + req.getKode());
            }
            akun.setKode(req.getKode());
        }
        if (req.getNama() != null) akun.setNama(req.getNama());
        if (req.getTipe() != null) {
            if (!KasConstant.TipeAkun.VALID.contains(req.getTipe())) {
                throw new BusinessException("Tipe akun harus KAS atau BANK");
            }
            akun.setTipe(req.getTipe());
        }
        akun.setNomorRekening(req.getNomorRekening());
        akun.setAtasNama(req.getAtasNama());
        if (req.getIsDefault() != null) akun.setIsDefault(req.getIsDefault());
        if (req.getIsAktif() != null) akun.setIsAktif(req.getIsAktif());
        if (req.getStatus() != null) akun.setStatus(req.getStatus());
        // saldoBerjalan sengaja TIDAK diubah lewat update — hanya via engine.
        akun.setUpdatedBy(JwtContext.getCurrentUserId());

        return mapToResponse(akunKasRepository.save(akun));
    }

    public Boolean delete(Long id, Long perusahaanId) {
        AkunKas akun = akunKasRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Akun kas tidak ditemukan"));
        // Soft-delete agar jejak mutasi tetap konsisten.
        akun.setStatus("0");
        akun.setIsAktif(false);
        akun.setUpdatedBy(JwtContext.getCurrentUserId());
        akunKasRepository.save(akun);
        log.info("Akun kas {} di-nonaktifkan (soft-delete)", id);
        return true;
    }

    private void setTenant(AkunKas akun, Long perusahaanId, Long cabangId) {
        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        akun.setPerusahaan(perusahaan);
        if (cabangId != null) {
            Cabang cabang = new Cabang();
            cabang.setId(cabangId);
            akun.setCabang(cabang);
        }
    }

    private AkunKasResponse mapToResponse(AkunKas a) {
        return AkunKasResponse.builder()
                .id(a.getId()).kode(a.getKode()).nama(a.getNama()).tipe(a.getTipe())
                .nomorRekening(a.getNomorRekening()).atasNama(a.getAtasNama())
                .saldoAwal(a.getSaldoAwal()).saldoBerjalan(a.getSaldoBerjalan())
                .isDefault(a.getIsDefault()).isAktif(a.getIsAktif()).status(a.getStatus())
                .createdAt(a.getCreatedAt()).updatedAt(a.getUpdatedAt())
                .build();
    }
}
