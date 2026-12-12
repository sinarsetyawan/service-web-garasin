package com.bengkel.mitra_bengkel.service.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingAntrianCleanupScheduler {

    private final BookingAntrianCleanupService cleanupService;

    @Scheduled(cron = "${scheduler.booking-antrian.cleanup.cron:0 0 3 * * ?}", zone = "Asia/Jakarta")
    public void autoCancelStaleRecords() {
        log.info("Memulai auto-cancel booking/antrian stale (scheduler harian).");
        try {
            cleanupService.runDailyCleanup();
        } catch (Exception e) {
            log.error("Gagal menjalankan auto-cancel booking/antrian stale.", e);
        }
    }
}
