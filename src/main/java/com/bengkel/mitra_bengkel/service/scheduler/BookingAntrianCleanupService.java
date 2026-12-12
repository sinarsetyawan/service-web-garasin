package com.bengkel.mitra_bengkel.service.scheduler;

import com.bengkel.mitra_bengkel.constant.AntrianStatus;
import com.bengkel.mitra_bengkel.constant.BookingStatus;
import com.bengkel.mitra_bengkel.entity.Antrian;
import com.bengkel.mitra_bengkel.entity.BookingService;
import com.bengkel.mitra_bengkel.repository.AntrianRepository;
import com.bengkel.mitra_bengkel.repository.BookingServiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingAntrianCleanupService {

    private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");

    private final AntrianRepository antrianRepository;
    private final BookingServiceRepository bookingServiceRepository;

    /**
     * Batalkan otomatis booking/antrian stale (tanggal sebelum hari ini).
     * Antrian ON_PROGRESS tidak diubah; booking dengan antrian ON_PROGRESS dilewati.
     */
    @Transactional
    public void runDailyCleanup() {
        LocalDateTime cutoff = LocalDate.now(JAKARTA).atStartOfDay();
        LocalDateTime now = LocalDateTime.now(JAKARTA);

        Set<Long> processedAntrianIds = new HashSet<>();
        Set<Long> processedBookingIds = new HashSet<>();
        int antrianCancelled = 0;
        int bookingCancelled = 0;

        List<Antrian> staleAntrian = antrianRepository.findStaleForAutoCancel(
                cutoff,
                List.of(AntrianStatus.WAITING, AntrianStatus.CALLING));

        for (Antrian antrian : staleAntrian) {
            antrian.setStatusAntrian(AntrianStatus.CANCEL);
            antrian.setUpdatedBy(null);
            antrian.setUpdatedAt(now);
            antrianRepository.save(antrian);
            processedAntrianIds.add(antrian.getId());
            antrianCancelled++;

            if (antrian.getBookingServiceId() != null) {
                Long bookingId = antrian.getBookingServiceId();
                bookingServiceRepository.findById(bookingId).ifPresent(booking -> {
                    if (!BookingStatus.CANCEL.equals(booking.getStatusBooking())
                            && !BookingStatus.DONE.equals(booking.getStatusBooking())
                            && !BookingStatus.NO_SHOW.equals(booking.getStatusBooking())) {
                        booking.setStatusBooking(BookingStatus.CANCEL);
                        booking.setUpdatedBy(null);
                        booking.setUpdatedAt(now);
                        bookingServiceRepository.save(booking);
                        processedBookingIds.add(bookingId);
                    }
                });
            }
        }

        bookingCancelled = processedBookingIds.size();

        List<BookingService> staleBookings = bookingServiceRepository.findStaleForAutoCancel(
                cutoff,
                List.of(BookingStatus.BOOKED, BookingStatus.CHECKIN),
                AntrianStatus.ON_PROGRESS);

        for (BookingService booking : staleBookings) {
            if (processedBookingIds.contains(booking.getId())) {
                continue;
            }

            booking.setStatusBooking(BookingStatus.CANCEL);
            booking.setUpdatedBy(null);
            booking.setUpdatedAt(now);
            bookingServiceRepository.save(booking);
            processedBookingIds.add(booking.getId());
            bookingCancelled++;

            Antrian antrian = booking.getAntrian();
            if (antrian != null
                    && !processedAntrianIds.contains(antrian.getId())
                    && !AntrianStatus.ON_PROGRESS.equals(antrian.getStatusAntrian())
                    && !AntrianStatus.DONE.equals(antrian.getStatusAntrian())
                    && !AntrianStatus.CANCEL.equals(antrian.getStatusAntrian())) {
                antrian.setStatusAntrian(AntrianStatus.CANCEL);
                antrian.setUpdatedBy(null);
                antrian.setUpdatedAt(now);
                antrianRepository.save(antrian);
                processedAntrianIds.add(antrian.getId());
                antrianCancelled++;
            }
        }

        log.info("Auto-cancel stale booking/antrian selesai (cutoff={}): {} antrian, {} booking dibatalkan.",
                cutoff, antrianCancelled, bookingCancelled);
    }
}
