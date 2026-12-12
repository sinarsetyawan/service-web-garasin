package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.transaksibarang.TransaksiBarangResponse;
import com.bengkel.mitra_bengkel.entity.TransaksiBarang;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.repository.TransaksiBarangRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransaksiBarangService {

    private static final Logger log = LoggerFactory.getLogger(TransaksiBarangService.class);

    private final TransaksiBarangRepository transaksiBarangRepository;

    public PaginationResponse<TransaksiBarangResponse> getAllWithPagination(
            int page, int perPage,
            Long idBarang, Long idTransaksi,
            String search,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId) {

        String searchNorm = (search != null && !search.trim().isEmpty()) ? search.trim() : null;

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                startDateTime = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE).atStartOfDay();
            } catch (DateTimeParseException e) {
                throw new BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                endDateTime = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE).atTime(LocalTime.MAX);
            } catch (DateTimeParseException e) {
                throw new BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (startDateTime != null && endDateTime != null && startDateTime.isAfter(endDateTime)) {
            throw new BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("transaksi.tanggalServis").descending());

        Page<TransaksiBarang> tbPage = transaksiBarangRepository.findAllWithFilter(
                perusahaanId, cabangId, idBarang, idTransaksi, searchNorm, startDateTime, endDateTime, pageable);

        List<TransaksiBarangResponse> data = tbPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();

        log.info("getAllWithPagination TransaksiBarang: {} data ditemukan (page {}/{})",
                data.size(), page, tbPage.getTotalPages());

        return PaginationResponse.<TransaksiBarangResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(tbPage.getTotalElements())
                .totalPages(tbPage.getTotalPages())
                .hasNext(tbPage.hasNext())
                .hasPrevious(tbPage.hasPrevious())
                .build();
    }

    private TransaksiBarangResponse mapToResponse(TransaksiBarang tb) {
        BigDecimal hargaSatuan = tb.getHargaBarangSnapshot();
        BigDecimal totalHarga = tb.getSubtotal();
        if (totalHarga == null && hargaSatuan != null && tb.getJumlah() != null) {
            totalHarga = hargaSatuan.multiply(BigDecimal.valueOf(tb.getJumlah()));
        }

        String namaBarang = tb.getNamaBarangSnapshot() != null ? tb.getNamaBarangSnapshot() : tb.getNamaBarang();

        return TransaksiBarangResponse.builder()
                .id(tb.getId())
                .idBarang(tb.getBarang() != null ? tb.getBarang().getId() : null)
                .namaBarang(namaBarang)
                .kodeBarang(tb.getKodeBarang())
                .satuan(tb.getSatuan())
                .jumlah(tb.getJumlah())
                .hargaSatuan(hargaSatuan)
                .hargaJual(hargaSatuan)
                .totalHarga(totalHarga)
                .idTransaksi(tb.getTransaksi() != null ? tb.getTransaksi().getId() : null)
                .kodeTransaksi(tb.getTransaksi() != null ? tb.getTransaksi().getKodeTransaksi() : null)
                .tanggalKeluar(tb.getTransaksi() != null ? tb.getTransaksi().getTanggalServis() : null)
                .keterangan(tb.getTransaksi() != null ? tb.getTransaksi().getKeterangan() : null)
                .build();
    }
}
