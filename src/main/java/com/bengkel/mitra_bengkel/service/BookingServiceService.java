package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.constant.AntrianStatus;
import com.bengkel.mitra_bengkel.constant.BookingStatus;
import com.bengkel.mitra_bengkel.constant.ChannelBooking;
import com.bengkel.mitra_bengkel.dto.booking.BookingDailySummaryResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.booking.CreateBookingServiceRequest;
import com.bengkel.mitra_bengkel.dto.booking.BookingServiceResponse;
import com.bengkel.mitra_bengkel.dto.booking.BookingLayananItemResponse;
import com.bengkel.mitra_bengkel.dto.booking.BookingLookupResponse;
import com.bengkel.mitra_bengkel.dto.booking.UpdateBookingServiceRequest;
import com.bengkel.mitra_bengkel.entity.Antrian;
import com.bengkel.mitra_bengkel.entity.BookingService;
import com.bengkel.mitra_bengkel.entity.BookingServiceLayanan;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.KuotaAntrian;
import com.bengkel.mitra_bengkel.entity.Layanan;
import com.bengkel.mitra_bengkel.entity.Pelanggan;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.repository.AntrianRepository;
import com.bengkel.mitra_bengkel.repository.BookingServiceRepository;
import com.bengkel.mitra_bengkel.repository.BookingServiceLayananRepository;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.KuotaAntrianRepository;
import com.bengkel.mitra_bengkel.repository.LayananRepository;
import com.bengkel.mitra_bengkel.repository.PelangganRepository;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.QuotaWarningException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.util.JwtContext;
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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingServiceService {

    private static final Logger log = LoggerFactory.getLogger(BookingServiceService.class);
    private final BookingServiceRepository bookingServiceRepository;
    private final BookingServiceLayananRepository bookingServiceLayananRepository;
    private final AntrianRepository antrianRepository;
    private final PelangganRepository pelangganRepository;
    private final CabangRepository cabangRepository;
    private final KuotaAntrianRepository kuotaAntrianRepository;
    private final AntrianService antrianService;
    private final OperasionalService operasionalService;
    private final NomorTransaksiService nomorTransaksiService;
    private final LayananRepository layananRepository;
    private final LayananCabangService layananCabangService;

    public PaginationResponse<BookingServiceResponse> getAllBookingsWithPagination(int page, int perPage,
            String search, String status, String startDate, String endDate, Long perusahaanId) {
        log.info(
                "Mengambil booking service dengan pagination - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}",
                page, perPage, search, status, startDate, endDate);

        if (status != null && status.trim().isEmpty()) {
            status = null;
        }

        LocalDate startDateParsed = null;
        LocalDate endDateParsed = null;
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                startDateParsed = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE);
            } catch (DateTimeParseException e) {
                throw new BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                endDateParsed = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE);
            } catch (DateTimeParseException e) {
                throw new BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
            }
        }
        if (startDateParsed != null && endDateParsed != null && startDateParsed.isAfter(endDateParsed)) {
            throw new BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<BookingService> bookingPage;

        if (search != null && !search.trim().isEmpty()) {
            String trimmed = search.trim();
            if (trimmed.toUpperCase().startsWith("BK")) {
                bookingPage = bookingServiceRepository.searchByKodeBookingPrefixAndTenantAndStatus(
                        trimmed.toUpperCase(), perusahaanId, status, startDateParsed, endDateParsed, pageable);
            } else {
                bookingPage = bookingServiceRepository.searchByPelangganOrAntrianAndTenantAndStatus(
                        trimmed, perusahaanId, status, startDateParsed, endDateParsed, pageable);
            }
        } else {
            bookingPage = bookingServiceRepository.findAllByPerusahaanIdAndStatus(perusahaanId, status,
                    startDateParsed, endDateParsed, pageable);
        }

        List<BookingServiceResponse> data = bookingPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        attachLayananItems(data, bookingPage.getContent());

        PaginationResponse<BookingServiceResponse> response = PaginationResponse.<BookingServiceResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(bookingPage.getTotalElements())
                .totalPages(bookingPage.getTotalPages())
                .hasNext(bookingPage.hasNext())
                .hasPrevious(bookingPage.hasPrevious())
                .build();

        log.info("Berhasil mengambil {} booking service dari total {} booking", data.size(),
                bookingPage.getTotalElements());
        return response;
    }

    public List<BookingDailySummaryResponse> getDailySummary(String month, Long perusahaanId) {
        log.info("Mengambil daily summary booking bulan: {} untuk perusahaan: {}", month, perusahaanId);
        LocalDate startDate = LocalDate.parse(month + "-01");
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        List<Object[]> rows = bookingServiceRepository.countDailyByChannel(perusahaanId, startDate, endDate);

        java.util.Map<String, BookingDailySummaryResponse> map = new java.util.LinkedHashMap<>();
        for (Object[] row : rows) {
            // row[0]=tanggal(Date/LocalDate), row[1]=channel(String), row[2]=jumlah(Long/BigInteger)
            String tanggal = row[0].toString(); // "YYYY-MM-DD"
            String channel = row[1] != null ? row[1].toString() : "";
            long jumlah = ((Number) row[2]).longValue();

            BookingDailySummaryResponse summary = map.computeIfAbsent(tanggal, d ->
                    BookingDailySummaryResponse.builder().tanggal(d).build());

            switch (channel) {
                case ChannelBooking.ONLINE     -> summary.setOnline(summary.getOnline() + jumlah);
                case ChannelBooking.WALK_IN    -> summary.setWalkIn(summary.getWalkIn() + jumlah);
                case ChannelBooking.FRONTDESK  -> summary.setFrontdesk(summary.getFrontdesk() + jumlah);
                default -> {}
            }
            summary.setTotal(summary.getTotal() + jumlah);
        }
        return new java.util.ArrayList<>(map.values());
    }

    public BookingServiceResponse saveBooking(CreateBookingServiceRequest request, Long perusahaanId) {
        log.info("Menyimpan booking baru untuk pelanggan: {}, channel: {}",
                request.getPelangganId(), request.getChannelBooking());

        Long userId = JwtContext.getCurrentUserId();

        // 1. Validate channel
        String channel = request.getChannelBooking();
        if (channel == null || !ChannelBooking.ALL.contains(channel)) {
            throw new BusinessException("channelBooking tidak valid. Pilihan: ONLINE, WALK_IN, FRONTDESK");
        }

        // 2. Resolve pelanggan
        Pelanggan pelanggan = pelangganRepository.findById(request.getPelangganId().intValue())
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        // 3. Resolve cabang dari JWT
        Long cabangId = JwtContext.getCurrentCabangId();
        if (cabangId == null) {
            throw new BusinessException("Cabang tidak ditemukan pada token autentikasi");
        }
        Cabang cabang = cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        // 4. Resolve booking date
        LocalDateTime tanggalBooking = request.getTanggalBooking() != null
                ? request.getTanggalBooking()
                : LocalDateTime.now();
        LocalDate bookingDate = tanggalBooking.toLocalDate();
        LocalDateTime startOfDay = bookingDate.atStartOfDay();
        LocalDateTime endOfDay = bookingDate.atTime(LocalTime.MAX);

        // 4b. Validasi hari libur operasional
        if (operasionalService.isCabangLibur(cabangId, bookingDate)) {
            throw new BusinessException(
                    "Cabang tidak beroperasi pada tanggal " + bookingDate + ". Silakan pilih tanggal lain.");
        }

        // 5. Cek kuota
        KuotaAntrian kuota = kuotaAntrianRepository.findByPerusahaanIdAndCabangId(perusahaanId, cabangId)
                .orElseThrow(() -> new BusinessException(
                        "Kuota cabang belum dikonfigurasi. Hubungi admin untuk set kuota."));
        enforceQuota(channel, cabangId, kuota, startOfDay, endOfDay, bookingDate, request.getOverrideWalkIn());

        // 6. Tentukan status awal: walk-in hari H langsung CHECKIN, lainnya BOOKED
        boolean isWalkInToday = ChannelBooking.WALK_IN.equals(channel)
                && bookingDate.equals(LocalDate.now());
        String statusBooking = isWalkInToday ? BookingStatus.CHECKIN : BookingStatus.BOOKED;

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        // 7. Bila walk-in hari H → buat antrian dulu
        Antrian savedAntrian = null;
        if (isWalkInToday) {
            savedAntrian = createAntrianForBooking(pelanggan, perusahaan, cabang, bookingDate, userId);
        }

        // 8. Simpan booking
        String kodeBooking = nomorTransaksiService.generateKodeBooking(
                perusahaanId, cabangId, bookingDate);

        BookingService booking = BookingService.builder()
                .antrian(savedAntrian)
                .pelanggan(pelanggan)
                .tanggalBooking(tanggalBooking)
                .statusBooking(statusBooking)
                .channelBooking(channel)
                .waktuMulai(request.getWaktuMulai())
                .waktuSelesai(request.getWaktuSelesai())
                .kodeBooking(kodeBooking)
                .keluhan(normalizeKeluhan(request.getKeluhan()))
                .createdBy(userId)
                .perusahaan(perusahaan)
                .cabang(cabang)
                .build();

        BookingService savedBooking = bookingServiceRepository.save(booking);

        syncLayananItems(savedBooking, request.getLayananIds(), cabangId, perusahaanId);

        // 9. Link antrian → booking (untuk walk-in hari H)
        if (savedAntrian != null) {
            savedAntrian.setBookingServiceId(savedBooking.getId());
            antrianRepository.save(savedAntrian);
            // Push realtime ke display antrian: antrian WAITING walk-in hari-H langsung tampil.
            antrianService.broadcastAntrianCreated(savedAntrian);
        }

        log.info("Booking ID: {} (status={}, channel={}, antrianId={})",
                savedBooking.getId(), statusBooking, channel,
                savedAntrian != null ? savedAntrian.getId() : null);
        return mapToResponse(savedBooking);
    }

    public BookingLookupResponse lookupByKode(String kodeBooking, Long cabangId, Long perusahaanId) {
        if (kodeBooking == null || kodeBooking.isBlank()) {
            throw new BusinessException("Kode booking wajib diisi");
        }
        if (cabangId == null) {
            throw new BusinessException("Cabang tidak ditemukan pada token autentikasi");
        }

        BookingService booking = bookingServiceRepository
                .findByKodeBookingAndCabangIdAndPerusahaanId(kodeBooking.trim().toUpperCase(), cabangId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking tidak ditemukan"));

        if (BookingStatus.CANCEL.equals(booking.getStatusBooking())
                || BookingStatus.NO_SHOW.equals(booking.getStatusBooking())) {
            throw new ResourceNotFoundException("Booking tidak ditemukan atau sudah dibatalkan");
        }

        List<BookingLayananItemResponse> items = bookingServiceLayananRepository
                .findByBookingServiceIdOrderByIdAsc(booking.getId()).stream()
                .map(this::toLayananItemResponse)
                .collect(Collectors.toList());

        Antrian antrian = booking.getAntrian();
        Pelanggan pelanggan = booking.getPelanggan();
        if (pelanggan == null && antrian != null) {
            pelanggan = antrian.getPelanggan();
        }

        return BookingLookupResponse.builder()
                .id(booking.getId())
                .kodeBooking(booking.getKodeBooking())
                .keluhan(booking.getKeluhan())
                .layananItems(items)
                .pelangganId(pelanggan != null ? pelanggan.getId().longValue() : null)
                .namaPelanggan(pelanggan != null ? pelanggan.getNama() : null)
                .emailPelanggan(pelanggan != null ? pelanggan.getEmail() : null)
                .noHpPelanggan(pelanggan != null ? pelanggan.getNoHp() : null)
                .build();
    }

    private BookingLayananItemResponse toLayananItemResponse(BookingServiceLayanan item) {
        return BookingLayananItemResponse.builder()
                .layananId(item.getLayanan() != null ? item.getLayanan().getId() : null)
                .kodeLayanan(item.getKodeLayananSnapshot())
                .namaLayanan(item.getNamaLayananSnapshot())
                .hargaLayanan(item.getHargaLayananSnapshot())
                .durasi(item.getDurasiSnapshot())
                .build();
    }

    private void attachLayananItems(List<BookingServiceResponse> responses, List<BookingService> bookings) {
        if (responses.isEmpty()) {
            return;
        }
        for (BookingServiceResponse resp : responses) {
            List<BookingLayananItemResponse> items = bookingServiceLayananRepository
                    .findByBookingServiceIdOrderByIdAsc(resp.getId()).stream()
                    .map(this::toLayananItemResponse)
                    .collect(Collectors.toList());
            resp.setLayananItems(items);
        }
    }

    private String normalizeKeluhan(String keluhan) {
        if (keluhan == null) {
            return null;
        }
        String trimmed = keluhan.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void syncLayananItems(BookingService booking, List<Long> layananIds, Long cabangId, Long perusahaanId) {
        if (layananIds == null) {
            return;
        }

        List<BookingServiceLayanan> existing = bookingServiceLayananRepository
                .findByBookingServiceIdOrderByIdAsc(booking.getId());
        if (!existing.isEmpty()) {
            bookingServiceLayananRepository.deleteAll(existing);
        }

        if (layananIds.isEmpty()) {
            return;
        }

        List<BookingServiceLayanan> newItems = new ArrayList<>();
        for (Long layananId : layananIds) {
            if (layananId == null) {
                throw new BusinessException("layananId tidak valid");
            }
            Layanan layanan = layananRepository.findByIdAndPerusahaanId(layananId, perusahaanId)
                    .orElseThrow(() -> new BusinessException("Layanan tidak ditemukan: " + layananId));

            String nama = layananCabangService.resolveNama(layanan, cabangId);
            BigDecimal harga = layananCabangService.resolveHarga(layanan, cabangId);
            Integer durasi = layananCabangService.resolveDurasi(layanan, cabangId);

            newItems.add(BookingServiceLayanan.builder()
                    .bookingService(booking)
                    .layanan(layanan)
                    .kodeLayananSnapshot(layanan.getKodeLayanan())
                    .namaLayananSnapshot(nama)
                    .hargaLayananSnapshot(harga)
                    .durasiSnapshot(durasi)
                    .perusahaanId(perusahaanId)
                    .cabangId(cabangId)
                    .build());
        }
        bookingServiceLayananRepository.saveAll(newItems);
    }

    public BookingServiceResponse updateBooking(Long id, UpdateBookingServiceRequest request, Long perusahaanId) {
        log.info("Mengupdate booking service dengan ID: {}", id);

        BookingService booking = bookingServiceRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking service tidak ditemukan"));

        if (request.getAntrianId() != null) {
            Antrian antrian = antrianRepository.findById(request.getAntrianId())
                    .orElseThrow(() -> new ResourceNotFoundException("Antrian tidak ditemukan"));
            booking.setAntrian(antrian);
        }

        if (request.getTanggalBooking() != null) {
            LocalDate newBookingDate = request.getTanggalBooking().toLocalDate();
            Long cabangIdForCheck = booking.getCabang() != null ? booking.getCabang().getId() : null;
            if (cabangIdForCheck != null && operasionalService.isCabangLibur(cabangIdForCheck, newBookingDate)) {
                throw new BusinessException(
                        "Cabang tidak beroperasi pada tanggal " + newBookingDate + ". Silakan pilih tanggal lain.");
            }
            booking.setTanggalBooking(request.getTanggalBooking());
        }

        if (request.getStatusBooking() != null) {
            booking.setStatusBooking(request.getStatusBooking());
        }

        if (request.getChannelBooking() != null) {
            if (!ChannelBooking.ALL.contains(request.getChannelBooking())) {
                throw new BusinessException("channelBooking tidak valid. Pilihan: ONLINE, WALK_IN, FRONTDESK");
            }
            booking.setChannelBooking(request.getChannelBooking());
        }

        booking.setWaktuMulai(request.getWaktuMulai());
        booking.setWaktuSelesai(request.getWaktuSelesai());

        if (request.getKeluhan() != null) {
            booking.setKeluhan(normalizeKeluhan(request.getKeluhan()));
        }

        Long userId = JwtContext.getCurrentUserId();
        booking.setUpdatedBy(userId);

        BookingService updatedBooking = bookingServiceRepository.save(booking);

        if (request.getLayananIds() != null) {
            Long cabangId = booking.getCabang() != null ? booking.getCabang().getId() : JwtContext.getCurrentCabangId();
            if (cabangId == null) {
                throw new BusinessException("Cabang tidak ditemukan pada token autentikasi");
            }
            syncLayananItems(updatedBooking, request.getLayananIds(), cabangId, perusahaanId);
        }

        // Sinkronisasi status ke antrian terkait (jika DONE atau CANCEL)
        String newBookingStatus = request.getStatusBooking();
        if ((BookingStatus.DONE.equals(newBookingStatus) || BookingStatus.CANCEL.equals(newBookingStatus))
                && updatedBooking.getAntrian() != null) {
            String antrianStatus = BookingStatus.DONE.equals(newBookingStatus)
                    ? AntrianStatus.DONE : AntrianStatus.CANCEL;
            Antrian linkedAntrian = updatedBooking.getAntrian();
            linkedAntrian.setStatusAntrian(antrianStatus);
            linkedAntrian.setUpdatedBy(userId);
            antrianRepository.save(linkedAntrian);
            log.info("Sinkronisasi status antrian ID: {} → {}", linkedAntrian.getId(), antrianStatus);
        }

        log.info("Berhasil mengupdate booking service dengan ID: {}", id);
        return mapToResponse(updatedBooking);
    }

    public BookingServiceResponse checkinBooking(Long id, Long perusahaanId, BigDecimal lat, BigDecimal lng) {
        log.info("Check-in booking ID: {}", id);

        BookingService booking = bookingServiceRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking service tidak ditemukan"));

        // Idempotent: kalau sudah CHECKIN, return as-is
        if (BookingStatus.CHECKIN.equals(booking.getStatusBooking()) && booking.getAntrian() != null) {
            log.info("Booking ID: {} sudah CHECKIN sebelumnya, mengembalikan data eksisting", id);
            return mapToResponse(booking);
        }

        if (!BookingStatus.BOOKED.equals(booking.getStatusBooking())) {
            throw new BusinessException(
                    "Hanya booking dengan status BOOKED yang dapat di-checkin (status saat ini: "
                            + booking.getStatusBooking() + ")");
        }

        if (booking.getCabang() == null) {
            throw new BusinessException("Cabang booking tidak terisi, tidak dapat membuat antrian");
        }

        // Validasi geofence: pelanggan harus berada dalam radius lokasi cabang.
        // Dilewati bila cabang belum punya koordinat atau radius belum di-set (opt-in per cabang).
        Cabang cabang = booking.getCabang();
        Integer radius = cabang.getRadiusMeter();
        if (radius != null && radius > 0
                && cabang.getLatitude() != null && cabang.getLongitude() != null) {
            if (lat == null || lng == null) {
                throw new BusinessException("Lokasi GPS diperlukan untuk check-in. Aktifkan izin lokasi.");
            }
            double jarak = haversineMeter(cabang.getLatitude(), cabang.getLongitude(), lat, lng);
            if (jarak > radius) {
                throw new BusinessException(String.format(
                        "Anda berada %.0f m dari lokasi bengkel. Check-in hanya dalam radius %d m — mohon hadir di tempat.",
                        jarak, radius));
            }
        }

        Long userId = JwtContext.getCurrentUserId();
        LocalDate bookingDate = booking.getTanggalBooking() != null
                ? booking.getTanggalBooking().toLocalDate()
                : LocalDate.now();
        LocalDate today = LocalDate.now();
        if (!bookingDate.equals(today)) {
            throw new BusinessException(String.format(
                    "Check-in hanya bisa dilakukan pada hari H. Tanggal booking: %s, hari ini: %s",
                    bookingDate, today));
        }

        Pelanggan pelanggan = booking.getPelanggan();
        if (pelanggan == null) {
            throw new BusinessException("Booking tidak memiliki referensi pelanggan");
        }

        Antrian antrian = createAntrianForBooking(
                pelanggan, booking.getPerusahaan(), booking.getCabang(), bookingDate, userId);
        antrian.setBookingServiceId(booking.getId());
        antrianRepository.save(antrian);

        booking.setAntrian(antrian);
        booking.setStatusBooking(BookingStatus.CHECKIN);
        booking.setUpdatedBy(userId);
        BookingService updated = bookingServiceRepository.save(booking);

        log.info("Booking ID: {} berhasil check-in (antrianId={}, nomorAntrian={})",
                id, antrian.getId(), antrian.getNomorAntrian());
        // Push realtime ke display antrian: antrian WAITING baru masuk daftar tunggu.
        antrianService.broadcastAntrianCreated(antrian);
        return mapToResponse(updated);
    }

    /** Jarak great-circle antara dua titik koordinat dalam meter (rumus Haversine). */
    private double haversineMeter(BigDecimal lat1, BigDecimal lon1, BigDecimal lat2, BigDecimal lon2) {
        final double R = 6371000; // radius bumi (meter)
        double dLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
        double dLon = Math.toRadians(lon2.doubleValue() - lon1.doubleValue());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1.doubleValue())) * Math.cos(Math.toRadians(lat2.doubleValue()))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public Boolean deleteBooking(Long id, Long perusahaanId) {
        log.info("Membatalkan booking service dengan ID: {}", id);

        BookingService booking = bookingServiceRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking service tidak ditemukan"));

        Long userId = JwtContext.getCurrentUserId();

        booking.setStatusBooking(BookingStatus.CANCEL);
        booking.setUpdatedBy(userId);
        bookingServiceRepository.save(booking);

        Antrian antrian = booking.getAntrian();
        if (antrian != null) {
            antrian.setStatusAntrian(AntrianStatus.CANCEL);
            antrian.setUpdatedBy(userId);
            antrianRepository.save(antrian);
        }

        log.info("Berhasil membatalkan booking service ID: {} dan antrian terkait", id);
        return true;
    }

    private void enforceQuota(String channel, Long cabangId, KuotaAntrian kuota,
            LocalDateTime startOfDay, LocalDateTime endOfDay, LocalDate bookingDate,
            Boolean overrideWalkIn) {

        if (ChannelBooking.ONLINE.equals(channel)) {
            long current = bookingServiceRepository.countActiveByChannelAndDate(
                    cabangId, ChannelBooking.ONLINE, startOfDay, endOfDay);
            int limit = kuota.getKuotaOnline() != null ? kuota.getKuotaOnline() : 0;
            if (current >= limit) {
                throw new BusinessException(String.format(
                        "Kuota online untuk tanggal %s sudah penuh (%d/%d)",
                        bookingDate, current, limit));
            }
        } else {
            // WALK_IN dan FRONTDESK dihitung gabungan vs kuota_walkin
            long current = bookingServiceRepository.countActiveByChannelsAndDate(
                    cabangId, List.of(ChannelBooking.WALK_IN, ChannelBooking.FRONTDESK),
                    startOfDay, endOfDay);
            int limit = kuota.getKuotaWalkin() != null ? kuota.getKuotaWalkin() : 0;
            if (current >= limit) {
                boolean strict = !Boolean.TRUE.equals(kuota.getForceWalkin());
                if (strict) {
                    throw new BusinessException(String.format(
                            "Kuota walk-in untuk tanggal %s sudah penuh (%d/%d)",
                            bookingDate, current, limit));
                } else if (!Boolean.TRUE.equals(overrideWalkIn)) {
                    throw new QuotaWarningException(String.format(
                            "Kuota walk-in untuk tanggal %s sudah penuh (%d/%d). Tetap ingin booking?",
                            bookingDate, current, limit));
                } else {
                    log.warn("Override kuota walk-in: tanggal={}, current={}, limit={}", bookingDate, current, limit);
                }
            }
        }
    }

    private Antrian createAntrianForBooking(Pelanggan pelanggan, Perusahaan perusahaan, Cabang cabang,
            LocalDate tanggal, Long userId) {
        String nomorAntrian = antrianService.generateNomorAntrian(perusahaan.getId(), cabang.getId(), tanggal);
        Antrian antrian = Antrian.builder()
                .pelanggan(pelanggan)
                .nomorAntrian(nomorAntrian)
                .statusAntrian(AntrianStatus.WAITING)
                .tanggalAntrian(tanggal.atStartOfDay())
                .checkinAt(LocalDateTime.now())
                .perusahaan(perusahaan)
                .cabang(cabang)
                .createdBy(userId)
                .updatedBy(userId)
                .build();
        return antrianRepository.save(antrian);
    }

    private BookingServiceResponse mapToResponse(BookingService booking) {
        Antrian antrian = booking.getAntrian();
        Cabang cabang = booking.getCabang() != null
                ? booking.getCabang()
                : (antrian != null ? antrian.getCabang() : null);

        List<BookingLayananItemResponse> layananItems = bookingServiceLayananRepository
                .findByBookingServiceIdOrderByIdAsc(booking.getId()).stream()
                .map(this::toLayananItemResponse)
                .collect(Collectors.toList());

        Pelanggan pelanggan = booking.getPelanggan();
        if (pelanggan == null && antrian != null) {
            pelanggan = antrian.getPelanggan();
        }

        return BookingServiceResponse.builder()
                .id(booking.getId())
                .antrianId(antrian != null ? antrian.getId() : null)
                .tanggalBooking(booking.getTanggalBooking())
                .statusBooking(booking.getStatusBooking())
                .channelBooking(booking.getChannelBooking())
                .waktuMulai(booking.getWaktuMulai())
                .waktuSelesai(booking.getWaktuSelesai())
                .createdAt(booking.getCreatedAt())
                .nomorAntrian(antrian != null ? antrian.getNomorAntrian() : null)
                .updatedAt(booking.getUpdatedAt())
                .namaCabang(cabang != null ? cabang.getNamaCabang() : null)
                .kodeCabang(cabang != null ? cabang.getKodeCabang() : null)
                .alamatCabang(cabang != null ? cabang.getAlamat() : null)
                .teleponCabang(cabang != null ? cabang.getTelepon() : null)
                .kodeBooking(booking.getKodeBooking())
                .keluhan(booking.getKeluhan())
                .namaPelanggan(pelanggan != null ? pelanggan.getNama() : null)
                .emailPelanggan(pelanggan != null ? pelanggan.getEmail() : null)
                .layananItems(layananItems)
                .build();
    }
}
