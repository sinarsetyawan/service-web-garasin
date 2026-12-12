package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.operasional.*;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Operasional;
import com.bengkel.mitra_bengkel.entity.OperasionalKhusus;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.OperasionalKhususRepository;
import com.bengkel.mitra_bengkel.repository.OperasionalRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class OperasionalService {

    private static final Logger log = LoggerFactory.getLogger(OperasionalService.class);
    private final OperasionalRepository operasionalRepository;
    private final OperasionalKhususRepository operasionalKhususRepository;
    private final CabangRepository cabangRepository;

    // ─── Validasi libur (dipakai BookingServiceService) ──────────────────────

    @Transactional(readOnly = true)
    public boolean isCabangLibur(Long cabangId, LocalDate tanggal) {
        // 1. Cek operasional_khusus dulu
        if (operasionalKhususRepository.findByCabangIdAndTanggal(cabangId, tanggal).isPresent()) {
            log.info("Tanggal {} ditandai sebagai libur khusus untuk cabang {}", tanggal, cabangId);
            return true;
        }
        // 2. Cek jadwal mingguan (ISO 1=Senin..7=Minggu)
        int hari = tanggal.getDayOfWeek().getValue();
        return operasionalRepository.findByCabangIdAndHari(cabangId, hari)
                .map(o -> Boolean.TRUE.equals(o.getIsLibur()))
                .orElse(false);
    }

    // ─── CRUD Operasional ─────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<OperasionalResponse> getAllOperasional(Long cabangId) {
        return operasionalRepository.findByCabangIdOrderByHari(cabangId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public OperasionalResponse saveOperasional(CreateOperasionalRequest request, Long cabangId) {
        log.info("Tambah operasional hari {} untuk cabang {}", request.getHari(), cabangId);
        Cabang cabang = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        Operasional entity = Operasional.builder()
                .hari(request.getHari())
                .namaHari(request.getNamaHari())
                .isLibur(request.getIsLibur() != null ? request.getIsLibur() : false)
                .jamBuka(parseTime(request.getJamBuka()))
                .jamTutup(parseTime(request.getJamTutup()))
                .cabang(cabang)
                .build();

        return toResponse(operasionalRepository.save(entity));
    }

    public OperasionalResponse updateOperasional(Long id, UpdateOperasionalRequest request, Long cabangId) {
        log.info("Update operasional ID {} untuk cabang {}", id, cabangId);
        Operasional entity = operasionalRepository.findByIdAndCabangId(id, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Operasional tidak ditemukan"));

        entity.setHari(request.getHari());
        entity.setNamaHari(request.getNamaHari());
        if (request.getIsLibur() != null) entity.setIsLibur(request.getIsLibur());
        entity.setJamBuka(parseTime(request.getJamBuka()));
        entity.setJamTutup(parseTime(request.getJamTutup()));

        return toResponse(operasionalRepository.save(entity));
    }

    public Boolean deleteOperasional(Long id, Long cabangId) {
        Operasional entity = operasionalRepository.findByIdAndCabangId(id, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Operasional tidak ditemukan"));
        operasionalRepository.delete(entity);
        return true;
    }

    // ─── CRUD OperasionalKhusus ───────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<OperasionalKhususResponse> getAllOperasionalKhusus(Long cabangId) {
        return operasionalKhususRepository.findByCabangIdOrderByTanggalDesc(cabangId).stream()
                .map(this::toKhususResponse)
                .collect(Collectors.toList());
    }

    public OperasionalKhususResponse saveOperasionalKhusus(CreateOperasionalKhususRequest request, Long cabangId) {
        log.info("Tambah libur khusus tanggal {} untuk cabang {}", request.getTanggal(), cabangId);
        Cabang cabang = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        if (operasionalKhususRepository.findByCabangIdAndTanggal(cabangId, request.getTanggal()).isPresent()) {
            throw new BusinessException("Tanggal " + request.getTanggal() + " sudah ada di daftar libur khusus");
        }

        OperasionalKhusus entity = OperasionalKhusus.builder()
                .tanggal(request.getTanggal())
                .keterangan(request.getKeterangan())
                .cabang(cabang)
                .build();

        return toKhususResponse(operasionalKhususRepository.save(entity));
    }

    public OperasionalKhususResponse updateOperasionalKhusus(Long id, UpdateOperasionalKhususRequest request, Long cabangId) {
        log.info("Update libur khusus ID {} untuk cabang {}", id, cabangId);
        OperasionalKhusus entity = operasionalKhususRepository.findByIdAndCabangId(id, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Libur khusus tidak ditemukan"));

        entity.setTanggal(request.getTanggal());
        entity.setKeterangan(request.getKeterangan());

        return toKhususResponse(operasionalKhususRepository.save(entity));
    }

    public Boolean deleteOperasionalKhusus(Long id, Long cabangId) {
        OperasionalKhusus entity = operasionalKhususRepository.findByIdAndCabangId(id, cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Libur khusus tidak ditemukan"));
        operasionalKhususRepository.delete(entity);
        return true;
    }

    // ─── Mappers ─────────────────────────────────────────────────────────────

    private OperasionalResponse toResponse(Operasional o) {
        return OperasionalResponse.builder()
                .id(o.getId())
                .hari(o.getHari())
                .namaHari(o.getNamaHari())
                .isLibur(o.getIsLibur())
                .jamBuka(o.getJamBuka())
                .jamTutup(o.getJamTutup())
                .cabangId(o.getCabang() != null ? o.getCabang().getId() : null)
                .namaCabang(o.getCabang() != null ? o.getCabang().getNamaCabang() : null)
                .createdAt(o.getCreatedAt())
                .build();
    }

    private OperasionalKhususResponse toKhususResponse(OperasionalKhusus ok) {
        return OperasionalKhususResponse.builder()
                .id(ok.getId())
                .tanggal(ok.getTanggal())
                .keterangan(ok.getKeterangan())
                .cabangId(ok.getCabang() != null ? ok.getCabang().getId() : null)
                .namaCabang(ok.getCabang() != null ? ok.getCabang().getNamaCabang() : null)
                .createdAt(ok.getCreatedAt())
                .build();
    }

    private LocalTime parseTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) return null;
        try {
            return LocalTime.parse(timeStr.trim().length() == 5 ? timeStr.trim() + ":00" : timeStr.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException("Format waktu tidak valid: " + timeStr + ". Gunakan format HH:mm");
        }
    }
}
