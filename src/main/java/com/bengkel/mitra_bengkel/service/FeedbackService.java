package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.FeedbackKategori;
import com.bengkel.mitra_bengkel.constant.FeedbackStatus;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.feedback.FeedbackRatingDto;
import com.bengkel.mitra_bengkel.dto.feedback.FeedbackReportSummary;
import com.bengkel.mitra_bengkel.dto.feedback.FeedbackResponse;
import com.bengkel.mitra_bengkel.entity.Feedback;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.FeedbackRepository;
import com.bengkel.mitra_bengkel.util.PaginationUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pengelolaan feedback pelanggan (sisi admin). Submission dilakukan via backend
 * mobile; layanan ini fokus pada list ter-agregat per transaksi, ubah status,
 * balas, dan hapus.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FeedbackService {

    private static final Logger log = LoggerFactory.getLogger(FeedbackService.class);

    private final FeedbackRepository feedbackRepository;

    public PaginationResponse<FeedbackResponse> getAllWithPagination(int page, int perPage, String search,
            String status, String kategori, Long cabangId, Long perusahaanId) {
        search = (search == null) ? "" : search.trim();
        status = (status == null || status.trim().isEmpty()) ? null : status.trim();
        kategori = (kategori == null || kategori.trim().isEmpty()) ? null : kategori.trim();

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage));
        Page<Long> transaksiIdsPage =
                feedbackRepository.findTransaksiIds(perusahaanId, cabangId, status, kategori, search, pageable);

        List<Long> transaksiIds = transaksiIdsPage.getContent();
        List<FeedbackResponse> data = buildAggregated(transaksiIds, perusahaanId);

        return PaginationResponse.<FeedbackResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(transaksiIdsPage.getTotalElements())
                .totalPages(transaksiIdsPage.getTotalPages())
                .hasNext(transaksiIdsPage.hasNext())
                .hasPrevious(transaksiIdsPage.hasPrevious())
                .build();
    }

    /**
     * Laporan feedback per cabang: filter bintang (bucket rata-rata) & rentang tanggal,
     * urut terbaru/terlama. cabangId 0 atau null = gabungan semua cabang.
     */
    @Transactional(readOnly = true)
    public PaginationResponse<FeedbackResponse> getReport(int page, int perPage, Long cabangId, Integer bintang,
            LocalDateTime startDate, LocalDateTime endDate, String sort, Long perusahaanId) {
        Long cabangFilter = (cabangId == null || cabangId == 0L) ? null : cabangId;
        Integer bintangFilter = (bintang != null && bintang >= 1 && bintang <= 5) ? bintang : null;
        boolean asc = "terlama".equalsIgnoreCase(sort) || "asc".equalsIgnoreCase(sort); // default: terbaru (DESC)

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage));
        Page<Long> idsPage = feedbackRepository.findTransaksiIdsForReport(
                perusahaanId, cabangFilter, bintangFilter, startDate, endDate, asc, pageable);

        List<FeedbackResponse> data = buildAggregated(idsPage.getContent(), perusahaanId);
        return PaginationResponse.<FeedbackResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(idsPage.getTotalElements())
                .totalPages(idsPage.getTotalPages())
                .hasNext(idsPage.hasNext())
                .hasPrevious(idsPage.hasPrevious())
                .build();
    }

    /** Ringkasan laporan: total transaksi, rata-rata bintang, dan distribusi per bintang (1..5). */
    @Transactional(readOnly = true)
    public FeedbackReportSummary getReportSummary(Long cabangId, LocalDateTime startDate, LocalDateTime endDate,
            Long perusahaanId) {
        Long cabangFilter = (cabangId == null || cabangId == 0L) ? null : cabangId;
        List<Object[]> rows = feedbackRepository.summarizeReport(perusahaanId, cabangFilter, startDate, endDate);

        Map<Integer, Long> distribusi = new LinkedHashMap<>();
        for (int b = 1; b <= 5; b++) {
            distribusi.put(b, 0L);
        }
        long total = 0;
        double weightedSum = 0; // Σ(rata_rata_bucket * jumlah) untuk rata-rata keseluruhan
        for (Object[] row : rows) {
            if (row[0] == null) continue;
            int bucket = ((Number) row[0]).intValue();
            long jml = ((Number) row[1]).longValue();
            double avgInBucket = row[2] == null ? 0 : ((Number) row[2]).doubleValue();
            if (bucket >= 1 && bucket <= 5) {
                distribusi.merge(bucket, jml, Long::sum);
            }
            total += jml;
            weightedSum += avgInBucket * jml;
        }
        double avgRating = total == 0 ? 0 : Math.round((weightedSum / total) * 10.0) / 10.0;

        return FeedbackReportSummary.builder()
                .totalFeedback(total)
                .avgRating(avgRating)
                .distribusi(distribusi)
                .build();
    }

    public FeedbackResponse getByTransaksi(Long transaksiId, Long perusahaanId) {
        List<Feedback> rows =
                feedbackRepository.findByTransaksi_IdAndPerusahaanIdOrderByKategoriAsc(transaksiId, perusahaanId);
        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("Feedback tidak ditemukan");
        }
        return toResponse(rows);
    }

    public FeedbackResponse updateStatus(Long transaksiId, String status, Long perusahaanId, Long userId) {
        if (status == null || !FeedbackStatus.ALL.contains(status)) {
            throw new BusinessException("Status feedback tidak valid");
        }
        List<Feedback> rows = requireRows(transaksiId, perusahaanId);
        for (Feedback f : rows) {
            f.setStatus(status);
            f.setUpdatedBy(userId);
        }
        feedbackRepository.saveAll(rows);
        log.info("Feedback transaksi={} status diubah ke {}", transaksiId, status);
        return toResponse(rows);
    }

    public FeedbackResponse reply(Long transaksiId, String balasan, Long perusahaanId, Long userId) {
        List<Feedback> rows = requireRows(transaksiId, perusahaanId);
        for (Feedback f : rows) {
            f.setBalasan(balasan);
            f.setUpdatedBy(userId);
        }
        feedbackRepository.saveAll(rows);
        log.info("Feedback transaksi={} dibalas admin", transaksiId);
        return toResponse(rows);
    }

    public void delete(Long transaksiId, Long perusahaanId) {
        List<Feedback> rows = requireRows(transaksiId, perusahaanId);
        feedbackRepository.deleteAll(rows);
        log.info("Feedback transaksi={} dihapus ({} baris)", transaksiId, rows.size());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private List<Feedback> requireRows(Long transaksiId, Long perusahaanId) {
        List<Feedback> rows =
                feedbackRepository.findByTransaksi_IdAndPerusahaanIdOrderByKategoriAsc(transaksiId, perusahaanId);
        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("Feedback tidak ditemukan");
        }
        return rows;
    }

    /** Susun response ter-agregat menjaga urutan transaksiIds dari query paginasi. */
    private List<FeedbackResponse> buildAggregated(List<Long> transaksiIds, Long perusahaanId) {
        if (transaksiIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Feedback> rows = feedbackRepository.findByTransaksiIds(perusahaanId, transaksiIds);
        Map<Long, List<Feedback>> byTransaksi = new LinkedHashMap<>();
        for (Long id : transaksiIds) {
            byTransaksi.put(id, new ArrayList<>());
        }
        for (Feedback f : rows) {
            byTransaksi.computeIfAbsent(f.getTransaksi().getId(), k -> new ArrayList<>()).add(f);
        }
        List<FeedbackResponse> result = new ArrayList<>();
        for (List<Feedback> group : byTransaksi.values()) {
            if (!group.isEmpty()) {
                result.add(toResponse(group));
            }
        }
        return result;
    }

    private FeedbackResponse toResponse(List<Feedback> rows) {
        Feedback first = rows.get(0);
        double avg = rows.stream().mapToInt(f -> f.getRating() == null ? 0 : f.getRating()).average().orElse(0);

        List<FeedbackRatingDto> ratings = rows.stream()
                .sorted(Comparator.comparingInt(f -> FeedbackKategori.ALL.indexOf(f.getKategori())))
                .map(f -> FeedbackRatingDto.builder()
                        .kategori(f.getKategori())
                        .rating(f.getRating())
                        .build())
                .toList();

        return FeedbackResponse.builder()
                .transaksiId(first.getTransaksi().getId())
                .kodeTransaksi(first.getTransaksi().getKodeTransaksi())
                .pelangganId(first.getPelanggan().getId())
                .pelangganNama(first.getPelanggan().getNama())
                .cabangId(first.getCabang().getId())
                .namaCabang(first.getCabang().getNamaCabang())
                .komentar(first.getKomentar())
                .balasan(first.getBalasan())
                .status(first.getStatus())
                .avgRating(Math.round(avg * 10.0) / 10.0)
                .createdAt(first.getCreatedAt())
                .ratings(ratings)
                .build();
    }
}
