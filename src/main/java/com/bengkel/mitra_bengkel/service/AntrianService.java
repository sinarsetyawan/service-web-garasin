package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.antrian.AntrianResponse;
import com.bengkel.mitra_bengkel.dto.antrian.CreateAntrianRequest;
import com.bengkel.mitra_bengkel.dto.antrian.QueueInfoResponse;
import com.bengkel.mitra_bengkel.dto.antrian.UpdateAntrianRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.entity.Antrian;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Loket;
import com.bengkel.mitra_bengkel.entity.Pelanggan;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.constant.AntrianStatus;
import com.bengkel.mitra_bengkel.constant.BookingStatus;
import com.bengkel.mitra_bengkel.entity.BookingService;
import com.bengkel.mitra_bengkel.repository.AntrianRepository;
import com.bengkel.mitra_bengkel.repository.BookingServiceRepository;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.LoketRepository;
import com.bengkel.mitra_bengkel.repository.PelangganRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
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
@Transactional
public class AntrianService {

    private static final Logger log = LoggerFactory.getLogger(AntrianService.class);

    private final AntrianRepository antrianRepository;
    private final PelangganRepository pelangganRepository;
    private final PerusahaanRepository perusahaanRepository;
    private final CabangRepository cabangRepository;
    private final LoketRepository loketRepository;
    private final BookingServiceRepository bookingServiceRepository;
    private final NotificationService notificationService;
    private final AntrianBroadcastService antrianBroadcastService;

    private Long perusahaanIdOf(Antrian a) {
        return a.getPerusahaan() != null ? a.getPerusahaan().getId() : null;
    }

    private Long cabangIdOf(Antrian a) {
        return a.getCabang() != null ? a.getCabang().getId() : null;
    }

    /**
     * Broadcast event ANTRIAN_CREATED untuk antrian yang dibuat di luar createAntrian()
     * (mis. dari check-in / walk-in booking yang menyimpan antrian langsung via repository).
     * Reuse mapping AntrianResponse agar payload konsisten dengan REST & event lain.
     */
    public void broadcastAntrianCreated(Antrian antrian) {
        antrianBroadcastService.broadcast(
                perusahaanIdOf(antrian),
                cabangIdOf(antrian),
                AntrianBroadcastService.TYPE_CREATED,
                mapToResponse(antrian));
    }

    @Transactional(readOnly = true)
    public PaginationResponse<AntrianResponse> getAllAntrianWithPagination(
            int page, int perPage, String search, String status,
            String startDate, String endDate,
            Long perusahaanId, Long cabangId) {

        log.info("Mengambil data antrian - page:{}, perPage:{}, search:{}, status:{}, startDate:{}, endDate:{}",
                page, perPage, search, status, startDate, endDate);

        String searchPattern = null;
        if (search != null && !search.trim().isEmpty()) {
            String trimmedSearch = search.trim();
            if (trimmedSearch.length() < 3) {
                log.warn("Search string terlalu pendek: '{}' - minimum 3 karakter diperlukan", trimmedSearch);
                throw new BusinessException("Minimal 3 karakter untuk pencarian");
            }
            searchPattern = trimmedSearch + "%";
        }

        String validatedStatus = null;
        if (status != null && !status.trim().isEmpty()) {
            validatedStatus = status.trim();
        }

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                startDateTime = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE).atStartOfDay();
                log.debug("Parsed startDate: {} -> {}", startDate, startDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format startDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", startDate);
                throw new BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                endDateTime = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE).atTime(LocalTime.MAX);
                log.debug("Parsed endDate: {} -> {}", endDate, endDateTime);
            } catch (DateTimeParseException e) {
                log.warn("Format endDate tidak valid: '{}' (gunakan format: yyyy-MM-dd)", endDate);
                throw new BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (startDateTime != null && endDateTime != null && startDateTime.isAfter(endDateTime)) {
            log.warn("startDate tidak boleh lebih besar dari endDate: {} > {}", startDateTime, endDateTime);
            throw new BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("tanggalAntrian").descending());

        Page<Antrian> antrianPage = antrianRepository.findAllWithFilter(
                perusahaanId, cabangId, searchPattern, validatedStatus, startDateTime, endDateTime, pageable);

        List<AntrianResponse> data = antrianPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();

        log.info("getAllAntrianWithPagination: {} data ditemukan (page {}/{})",
                data.size(), page, antrianPage.getTotalPages());

        return PaginationResponse.<AntrianResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(antrianPage.getTotalElements())
                .totalPages(antrianPage.getTotalPages())
                .hasNext(antrianPage.hasNext())
                .hasPrevious(antrianPage.hasPrevious())
                .build();
    }

    public AntrianResponse saveAntrian(CreateAntrianRequest request, Long perusahaanId, Long cabangId, Long createdBy) {
        Pelanggan pelanggan = pelangganRepository.findByIdAndPerusahaanId(request.getPelangganId().intValue(), perusahaanId)
                .orElseThrow(() -> new RuntimeException("Pelanggan tidak ditemukan"));

        Perusahaan perusahaan = perusahaanRepository.findById(perusahaanId)
                .orElseThrow(() -> new RuntimeException("Perusahaan tidak ditemukan"));

        Cabang cabang = cabangId != null ? cabangRepository.findById(cabangId).orElse(null) : null;

        String nomorAntrian = generateNomorAntrian(perusahaanId, cabangId, LocalDate.now());

        Antrian antrian = Antrian.builder()
                .pelanggan(pelanggan)
                .nomorAntrian(nomorAntrian)
                .statusAntrian(request.getStatusAntrian() != null ? request.getStatusAntrian() : com.bengkel.mitra_bengkel.constant.AntrianStatus.WAITING)
                .perusahaan(perusahaan)
                .cabang(cabang)
                .createdBy(createdBy)
                .updatedBy(createdBy)
                .build();

        antrianRepository.save(antrian);

        log.info("Antrian dibuat: nomorAntrian={}, pelangganId={}", nomorAntrian, request.getPelangganId());
        notificationService.notifyAntrian(antrian, NotificationService.TYPE_CREATED);
        AntrianResponse created = mapToResponse(antrian);
        antrianBroadcastService.broadcast(perusahaanIdOf(antrian), cabangIdOf(antrian), AntrianBroadcastService.TYPE_CREATED, created);
        return created;
    }

    public AntrianResponse updateAntrian(Long id, UpdateAntrianRequest request, Long perusahaanId, Long updatedBy) {
        Antrian antrian = antrianRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new RuntimeException("Antrian tidak ditemukan"));

        Pelanggan pelanggan = pelangganRepository.findByIdAndPerusahaanId(request.getPelangganId().intValue(), perusahaanId)
                .orElseThrow(() -> new RuntimeException("Pelanggan tidak ditemukan"));

        antrian.setPelanggan(pelanggan);
        String oldStatus = antrian.getStatusAntrian();
        String newStatus = request.getStatusAntrian();
        if (newStatus != null) {
            antrian.setStatusAntrian(newStatus);
        }

        // Saat status CALLING, nomor loket wajib dipilih & harus milik cabang antrian
        if (AntrianStatus.CALLING.equals(newStatus)) {
            if (request.getLoketId() == null) {
                throw new BusinessException("Nomor loket wajib dipilih saat memanggil antrian");
            }
            Loket loket = loketRepository.findByIdAndPerusahaanId(request.getLoketId(), perusahaanId)
                    .orElseThrow(() -> new BusinessException("Loket tidak ditemukan"));
            Long antrianCabangId = antrian.getCabang() != null ? antrian.getCabang().getId() : null;
            Long loketCabangId = loket.getCabang() != null ? loket.getCabang().getId() : null;
            if (antrianCabangId != null && !antrianCabangId.equals(loketCabangId)) {
                throw new BusinessException("Loket tidak sesuai dengan cabang antrian");
            }
            antrian.setLoket(loket);
        } else if (request.getLoketId() != null) {
            // Jika loket dikirim untuk status non-CALLING, tetap simpan referensinya
            loketRepository.findByIdAndPerusahaanId(request.getLoketId(), perusahaanId)
                    .ifPresent(antrian::setLoket);
        }
        antrian.setUpdatedBy(updatedBy);

        antrianRepository.save(antrian);

        // Sinkronisasi status ke booking terkait (jika ada)
        if (AntrianStatus.DONE.equals(newStatus) || AntrianStatus.CANCEL.equals(newStatus)) {
            String bookingStatus = AntrianStatus.DONE.equals(newStatus)
                    ? BookingStatus.DONE : BookingStatus.CANCEL;
            if (antrian.getBookingServiceId() != null) {
                bookingServiceRepository.findById(antrian.getBookingServiceId()).ifPresent(booking -> {
                    booking.setStatusBooking(bookingStatus);
                    booking.setUpdatedBy(updatedBy);
                    bookingServiceRepository.save(booking);
                    log.info("Sinkronisasi status booking ID: {} → {}", booking.getId(), bookingStatus);
                });
            }
        }

        // Notifikasi untuk setiap transisi status
        if (newStatus != null && !newStatus.equals(oldStatus)) {
            notificationService.notifyAntrianStatusChange(antrian, newStatus);
        }

        log.info("Antrian diupdate: id={}", id);
        AntrianResponse updated = mapToResponse(antrian);
        boolean callingTransition = AntrianStatus.CALLING.equals(newStatus) && !AntrianStatus.CALLING.equals(oldStatus);
        antrianBroadcastService.broadcast(
                perusahaanIdOf(antrian),
                cabangIdOf(antrian),
                callingTransition ? AntrianBroadcastService.TYPE_CALLING : AntrianBroadcastService.TYPE_UPDATED,
                updated);
        return updated;
    }

    /**
     * Panggil ulang antrian yang sedang dilayani: re-broadcast event ANTRIAN_RECALL
     * agar layar display mengumumkan ulang nomor antrian. Tidak mengubah data &
     * tidak mengirim push FCM (display-only).
     */
    public AntrianResponse recallAntrian(Long id, Long perusahaanId) {
        Antrian antrian = antrianRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new RuntimeException("Antrian tidak ditemukan"));

        String status = antrian.getStatusAntrian();
        if (!AntrianStatus.CALLING.equals(status) && !AntrianStatus.ON_PROGRESS.equals(status)) {
            throw new BusinessException("Hanya antrian yang sedang dipanggil/dilayani yang bisa dipanggil ulang");
        }
        if (antrian.getLoket() == null) {
            throw new BusinessException("Antrian belum memiliki loket, tidak bisa dipanggil ulang");
        }

        AntrianResponse response = mapToResponse(antrian);
        antrianBroadcastService.broadcast(perusahaanIdOf(antrian), cabangIdOf(antrian), AntrianBroadcastService.TYPE_RECALL, response);
        log.info("Antrian dipanggil ulang: id={}", id);
        return response;
    }

    public Boolean deleteAntrian(Long id, Long perusahaanId) {
        Antrian antrian = antrianRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElse(null);

        if (antrian == null) {
            return false;
        }

        Long perusahaanIdForBroadcast = perusahaanIdOf(antrian);
        Long cabangIdForBroadcast = cabangIdOf(antrian);
        antrianRepository.delete(antrian);
        log.info("Antrian dihapus: id={}", id);
        antrianBroadcastService.broadcastDeleted(perusahaanIdForBroadcast, cabangIdForBroadcast, id);
        return true;
    }

    @Transactional(readOnly = true)
    public QueueInfoResponse getQueueInfo(Long antrianId, Long perusahaanId) {
        Antrian antrian = antrianRepository.findByIdAndPerusahaanId(antrianId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Antrian tidak ditemukan"));

        LocalDate tanggal = antrian.getTanggalAntrian() != null
                ? antrian.getTanggalAntrian().toLocalDate()
                : LocalDate.now();
        LocalDateTime startOfDay = tanggal.atStartOfDay();
        LocalDateTime endOfDay = tanggal.atTime(LocalTime.MAX);
        Long cabangId = antrian.getCabang() != null ? antrian.getCabang().getId() : null;

        List<Antrian> servingList = antrianRepository.findCurrentlyServing(
                perusahaanId, cabangId, startOfDay, endOfDay);
        QueueInfoResponse.CurrentServing currentServing = null;
        if (!servingList.isEmpty()) {
            Antrian s = servingList.get(0);
            currentServing = QueueInfoResponse.CurrentServing.builder()
                    .id(s.getId())
                    .nomorAntrian(s.getNomorAntrian())
                    .statusAntrian(s.getStatusAntrian())
                    .namaPelanggan(s.getPelanggan() != null ? s.getPelanggan().getNama() : null)
                    .nomorLoket(s.getLoket() != null ? s.getLoket().getNomorLoket() : null)
                    .build();
        }

        long peopleAhead = antrianRepository.countAhead(
                perusahaanId, cabangId, antrian.getNomorAntrian(), startOfDay, endOfDay);
        long totalActive = antrianRepository.countActiveByDate(
                perusahaanId, cabangId, startOfDay, endOfDay);

        Pelanggan p = antrian.getPelanggan();
        Cabang c = antrian.getCabang();
        return QueueInfoResponse.builder()
                .id(antrian.getId())
                .nomorAntrian(antrian.getNomorAntrian())
                .statusAntrian(antrian.getStatusAntrian())
                .tanggalAntrian(antrian.getTanggalAntrian())
                .pelangganId(p != null ? p.getId().longValue() : null)
                .namaPelanggan(p != null ? p.getNama() : null)
                .noHpPelanggan(p != null ? p.getNoHp() : null)
                .cabangId(c != null ? c.getId() : null)
                .namaCabang(c != null ? c.getNamaCabang() : null)
                .currentServing(currentServing)
                .peopleAhead(peopleAhead)
                .totalActiveToday(totalActive)
                .build();
    }

    public String generateNomorAntrian(Long perusahaanId, Long cabangId, LocalDate tanggal) {
        LocalDate target = tanggal != null ? tanggal : LocalDate.now();
        LocalDateTime startOfDay = target.atStartOfDay();
        LocalDateTime endOfDay = target.atTime(23, 59, 59);

        String maxNomor = antrianRepository.findMaxNomorAntrianByDate(
                perusahaanId, cabangId, startOfDay, endOfDay);

        int nextNumber = 1;
        if (maxNomor != null) {
            try {
                nextNumber = Integer.parseInt(maxNomor) + 1;
            } catch (NumberFormatException e) {
                nextNumber = 1;
            }
        }

        return String.format("%03d", nextNumber);
    }

    private AntrianResponse mapToResponse(Antrian a) {
        Cabang cabang = a.getCabang();
        return AntrianResponse.builder()
                .id(a.getId())
                .nomorAntrian(a.getNomorAntrian())
                .statusAntrian(a.getStatusAntrian())
                .tanggalAntrian(a.getTanggalAntrian())
                .pelangganId(a.getPelanggan() != null ? a.getPelanggan().getId().longValue() : null)
                .namaPelanggan(a.getPelanggan() != null ? a.getPelanggan().getNama() : null)
                .noHpPelanggan(a.getPelanggan() != null ? a.getPelanggan().getNoHp() : null)
                .cabangId(cabang != null ? cabang.getId() : null)
                .kodeCabang(cabang != null ? cabang.getKodeCabang() : null)
                .namaCabang(cabang != null ? cabang.getNamaCabang() : null)
                .alamatCabang(cabang != null ? cabang.getAlamat() : null)
                .teleponCabang(cabang != null ? cabang.getTelepon() : null)
                .loketId(a.getLoket() != null ? a.getLoket().getId() : null)
                .nomorLoket(a.getLoket() != null ? a.getLoket().getNomorLoket() : null)
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
