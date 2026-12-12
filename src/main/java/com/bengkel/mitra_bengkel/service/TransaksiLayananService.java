package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.transaksi.TransaksiLayananHistoryResponse;
import com.bengkel.mitra_bengkel.entity.TransaksiLayanan;
import com.bengkel.mitra_bengkel.repository.TransaksiLayananRepository;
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
@Transactional(readOnly = true)
public class TransaksiLayananService {

    private static final Logger log = LoggerFactory.getLogger(TransaksiLayananService.class);
    private final TransaksiLayananRepository transaksiLayananRepository;

    public PaginationResponse<TransaksiLayananHistoryResponse> getHistoryWithPagination(
            int page, int perPage, String search, boolean manualOnly, Long perusahaanId, Long cabangId) {
        log.info("Mengambil history transaksi_layanan - page: {}, perPage: {}, search: {}, manualOnly: {}",
                page, perPage, search, manualOnly);

        if (search != null && search.trim().isEmpty()) {
            search = null;
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage),
                Sort.by("createdAt").descending());
        Page<TransaksiLayanan> historyPage = (search != null)
                ? transaksiLayananRepository.searchHistory(perusahaanId, cabangId, search, manualOnly, pageable)
                : transaksiLayananRepository.findHistory(perusahaanId, cabangId, manualOnly, pageable);

        List<TransaksiLayananHistoryResponse> data = historyPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<TransaksiLayananHistoryResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(historyPage.getTotalElements())
                .totalPages(historyPage.getTotalPages())
                .hasNext(historyPage.hasNext())
                .hasPrevious(historyPage.hasPrevious())
                .build();
    }

    private TransaksiLayananHistoryResponse mapToResponse(TransaksiLayanan tl) {
        var transaksi = tl.getTransaksi();
        var mekanik = tl.getMekanik();
        return TransaksiLayananHistoryResponse.builder()
                .id(tl.getId())
                .transaksiId(transaksi != null ? transaksi.getId() : null)
                .kodeTransaksi(transaksi != null ? transaksi.getKodeTransaksi() : null)
                .tanggalServis(transaksi != null ? transaksi.getTanggalServis() : null)
                .namaLayanan(tl.getNamaLayananSnapshot())
                .manual(tl.getLayanan() == null)
                .hargaLayanan(tl.getHargaLayananSnapshot())
                .durasi(tl.getDurasiLayananSnapshot())
                .mekanikNama(mekanik != null && mekanik.getUser() != null ? mekanik.getUser().getNama() : null)
                .statusServis(transaksi != null ? transaksi.getStatusServis() : null)
                .keterangan(tl.getKeterangan())
                .createdAt(tl.getCreatedAt())
                .build();
    }
}
