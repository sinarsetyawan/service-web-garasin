package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.stoklog.StokLogResponse;
import com.bengkel.mitra_bengkel.entity.StokLog;
import com.bengkel.mitra_bengkel.repository.StokLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StokLogService {

    private static final Logger log = LoggerFactory.getLogger(StokLogService.class);

    private final StokLogRepository stokLogRepository;

    public PaginationResponse<StokLogResponse> getAllStokLogWithPagination(
            int page, int perPage,
            String kodeBarang, String tipe, String referensiTipe,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId) {

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                startDateTime = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE).atStartOfDay();
                log.debug("Parsed startDate: {} -> {}", startDate, startDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format startDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", startDate);
                throw new com.bengkel.mitra_bengkel.exception.BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                endDateTime = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE).atTime(LocalTime.MAX);
                log.debug("Parsed endDate: {} -> {}", endDate, endDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format endDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", endDate);
                throw new com.bengkel.mitra_bengkel.exception.BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (startDateTime != null && endDateTime != null && startDateTime.isAfter(endDateTime)) {
            throw new com.bengkel.mitra_bengkel.exception.BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());

        Page<StokLog> logPage = stokLogRepository.findAllWithFilter(
                perusahaanId, cabangId, kodeBarang, tipe, referensiTipe, startDateTime, endDateTime, pageable);

        List<StokLogResponse> data = logPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();

        log.info("getAllStokLogWithPagination: {} data ditemukan (page {}/{})",
                data.size(), page, logPage.getTotalPages());

        return PaginationResponse.<StokLogResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .hasNext(logPage.hasNext())
                .hasPrevious(logPage.hasPrevious())
                .build();
    }

    private StokLogResponse mapToResponse(StokLog s) {
        return StokLogResponse.builder()
                .id(s.getId())
                .tipe(s.getTipe())
                .referensiTipe(s.getReferensiTipe())
                .referensiId(s.getReferensiId())
                .jumlah(s.getJumlah())
                .stokSebelum(s.getStokSebelum())
                .stokSesudah(s.getStokSesudah())
                .createdAt(s.getCreatedAt())
                .createdBy(s.getCreatedBy())
                .createdByNama(s.getCreatedByUser() != null ? s.getCreatedByUser().getNama() : null)
                .barangId(s.getBarang() != null ? s.getBarang().getId() : null)
                .kodeBarang(s.getBarang() != null ? s.getBarang().getKodeBarang() : null)
                .namaBarang(s.getBarang() != null ? s.getBarang().getNamaBarang() : null)
                .build();
    }
}
