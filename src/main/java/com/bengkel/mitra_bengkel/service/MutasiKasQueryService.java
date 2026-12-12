package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.KasConstant;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.kas.AkunKasResponse;
import com.bengkel.mitra_bengkel.dto.kas.ArusKasSummaryResponse;
import com.bengkel.mitra_bengkel.dto.kas.MutasiKasResponse;
import com.bengkel.mitra_bengkel.entity.AkunKas;
import com.bengkel.mitra_bengkel.entity.MutasiKas;
import com.bengkel.mitra_bengkel.repository.AkunKasRepository;
import com.bengkel.mitra_bengkel.repository.MutasiKasRepository;
import com.bengkel.mitra_bengkel.util.PaginationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Sisi baca modul Kas & Bank: daftar mutasi + ringkasan arus/saldo untuk laporan & UI. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MutasiKasQueryService {

    private final MutasiKasRepository mutasiKasRepository;
    private final AkunKasRepository akunKasRepository;

    public PaginationResponse<MutasiKasResponse> getMutasi(int page, int perPage, Long akunKasId,
            Long kategoriKasId, String arah, String referensiTipe, String status, String startDateStr,
            String endDateStr, Long perusahaanId) {

        LocalDateTime startDate = parseStart(startDateStr);
        LocalDateTime endDate = parseEnd(endDateStr);
        String ar = (arah != null && !arah.isBlank()) ? arah : null;
        String rt = (referensiTipe != null && !referensiTipe.isBlank()) ? referensiTipe : null;
        String st = (status != null && !status.isBlank()) ? status : null;

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("tanggal").descending());
        Page<MutasiKas> result = mutasiKasRepository.findAllByFilter(perusahaanId, akunKasId, kategoriKasId,
                ar, rt, st, startDate, endDate, pageable);

        List<MutasiKasResponse> data = result.getContent().stream().map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<MutasiKasResponse>builder()
                .data(data).currentPage(page).perPage(perPage)
                .totalItems(result.getTotalElements()).totalPages(result.getTotalPages())
                .hasNext(result.hasNext()).hasPrevious(result.hasPrevious())
                .build();
    }

    public ArusKasSummaryResponse getSummary(String startDateStr, String endDateStr, Long perusahaanId) {
        LocalDateTime startDate = parseStart(startDateStr);
        LocalDateTime endDate = parseEnd(endDateStr);

        BigDecimal totalMasuk = mutasiKasRepository.sumNominalByArah(perusahaanId, KasConstant.Arah.MASUK, startDate, endDate);
        BigDecimal totalKeluar = mutasiKasRepository.sumNominalByArah(perusahaanId, KasConstant.Arah.KELUAR, startDate, endDate);
        if (totalMasuk == null) totalMasuk = BigDecimal.ZERO;
        if (totalKeluar == null) totalKeluar = BigDecimal.ZERO;

        List<AkunKas> akunList = akunKasRepository.findAktifByPerusahaan(perusahaanId);
        BigDecimal totalKas = BigDecimal.ZERO;
        BigDecimal totalBank = BigDecimal.ZERO;
        for (AkunKas a : akunList) {
            BigDecimal saldo = a.getSaldoBerjalan() != null ? a.getSaldoBerjalan() : BigDecimal.ZERO;
            if (KasConstant.TipeAkun.BANK.equals(a.getTipe())) {
                totalBank = totalBank.add(saldo);
            } else {
                totalKas = totalKas.add(saldo);
            }
        }

        List<AkunKasResponse> saldoPerAkun = akunList.stream().map(a -> AkunKasResponse.builder()
                .id(a.getId()).kode(a.getKode()).nama(a.getNama()).tipe(a.getTipe())
                .saldoBerjalan(a.getSaldoBerjalan()).isDefault(a.getIsDefault()).build())
                .collect(Collectors.toList());

        return ArusKasSummaryResponse.builder()
                .totalMasuk(totalMasuk).totalKeluar(totalKeluar)
                .arusBersih(totalMasuk.subtract(totalKeluar))
                .totalSaldoKas(totalKas).totalSaldoBank(totalBank)
                .saldoPerAkun(saldoPerAkun)
                .build();
    }

    private LocalDateTime parseStart(String s) {
        return (s != null && !s.isBlank()) ? LocalDate.parse(s).atStartOfDay() : null;
    }

    private LocalDateTime parseEnd(String s) {
        return (s != null && !s.isBlank()) ? LocalDate.parse(s).atTime(23, 59, 59) : null;
    }

    private MutasiKasResponse mapToResponse(MutasiKas m) {
        return MutasiKasResponse.builder()
                .id(m.getId()).akunKasId(m.getAkunKasId())
                .akunKasNama(m.getAkunKas() != null ? m.getAkunKas().getNama() : null)
                .tanggal(m.getTanggal()).arah(m.getArah()).nominal(m.getNominal())
                .saldoSebelum(m.getSaldoSebelum()).saldoSesudah(m.getSaldoSesudah())
                .kategoriKasId(m.getKategoriKasId())
                .kategoriKasNama(m.getKategoriKas() != null ? m.getKategoriKas().getNama() : null)
                .pembayaranDetailId(m.getPembayaranDetailId())
                .referensiTipe(m.getReferensiTipe()).referensiId(m.getReferensiId())
                .keterangan(m.getKeterangan()).status(m.getStatus()).reversalOfId(m.getReversalOfId())
                .createdBy(m.getCreatedBy())
                .createdByNama(m.getCreatedByUser() != null ? m.getCreatedByUser().getNama() : null)
                .createdAt(m.getCreatedAt())
                .build();
    }
}
