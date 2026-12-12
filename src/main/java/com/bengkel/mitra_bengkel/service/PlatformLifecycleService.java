package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.PlatformStatus;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Logika terpusat untuk siklus hidup langganan platform (status_platform).
 *
 * Rumus tanggal kumulatif (tiap fase mulai saat fase sebelumnya berakhir):
 * <ul>
 *   <li>trial_ended_at           = trialStartedAt + 14 hari (hanya alur trial)</li>
 *   <li>platform_grace_until     = anchorEnd + 7 hari</li>
 *   <li>platform_limited_until   = platform_grace_until + 1 bulan</li>
 *   <li>platform_suspended_until = platform_limited_until + 3 bulan</li>
 *   <li>terminated_at            = platform_suspended_until + 6 bulan</li>
 * </ul>
 * Untuk alur trial anchorEnd = trial_ended_at; untuk tagihan overdue anchorEnd = jatuhTempo.
 */
@Slf4j
@Service
public class PlatformLifecycleService {

    public static final int TRIAL_DAYS = 14;
    public static final int GRACE_DAYS = 7;
    public static final int LIMITED_MONTHS = 1;
    public static final int SUSPENDED_MONTHS = 3;
    public static final int TERMINATED_MONTHS = 6;

    /**
     * Set jadwal untuk perusahaan baru (status TRIAL). Anchor = trialStartedAt.
     */
    public void applyTrialSchedule(Perusahaan perusahaan, LocalDateTime now) {
        perusahaan.setTrialStartedAt(now);
        LocalDateTime trialEnded = now.plusDays(TRIAL_DAYS);
        perusahaan.setTrialEndedAt(trialEnded);
        computeCascade(perusahaan, trialEnded);
        perusahaan.setStatusPlatform(PlatformStatus.TRIAL);
    }

    /**
     * Set jadwal cascade ketika tagihan bulanan jatuh tempo & belum dibayar.
     * Anchor = jatuhTempo (mulai langsung dari fase grace, tanpa trial).
     */
    public void applyOverdueSchedule(Perusahaan perusahaan, LocalDate jatuhTempo) {
        perusahaan.setTrialEndedAt(null);
        computeCascade(perusahaan, jatuhTempo.atStartOfDay());
        perusahaan.setStatusPlatform(PlatformStatus.GRACE_PERIOD);
    }

    /**
     * Hitung boundary grace/limited/suspended/terminated dari titik anchorEnd.
     */
    private void computeCascade(Perusahaan perusahaan, LocalDateTime anchorEnd) {
        LocalDateTime graceUntil = anchorEnd.plusDays(GRACE_DAYS);
        LocalDateTime limitedUntil = graceUntil.plusMonths(LIMITED_MONTHS);
        LocalDateTime suspendedUntil = limitedUntil.plusMonths(SUSPENDED_MONTHS);
        LocalDateTime terminatedAt = suspendedUntil.plusMonths(TERMINATED_MONTHS);

        perusahaan.setPlatformGraceUntil(graceUntil);
        perusahaan.setPlatformLimitedUntil(limitedUntil);
        perusahaan.setPlatformSuspendedUntil(suspendedUntil);
        perusahaan.setTerminatedAt(terminatedAt);
    }

    /**
     * Tentukan status seharusnya berdasarkan perbandingan now vs boundary.
     * Dipakai scheduler harian untuk menggeser status non-ACTIVE.
     */
    public String evaluateStatus(Perusahaan perusahaan, LocalDateTime now) {
        // Tidak ada jadwal cascade (mis. perusahaan dinonaktifkan manual oleh admin)
        // -> jangan ubah status agar tidak salah men-terminate.
        if (perusahaan.getTrialEndedAt() == null && perusahaan.getPlatformGraceUntil() == null) {
            return perusahaan.getStatusPlatform();
        }

        // Masih dalam masa trial
        LocalDateTime trialEnded = perusahaan.getTrialEndedAt();
        if (trialEnded != null && now.isBefore(trialEnded)) {
            return PlatformStatus.TRIAL;
        }

        LocalDateTime graceUntil = perusahaan.getPlatformGraceUntil();
        LocalDateTime limitedUntil = perusahaan.getPlatformLimitedUntil();
        LocalDateTime suspendedUntil = perusahaan.getPlatformSuspendedUntil();
        LocalDateTime terminatedAt = perusahaan.getTerminatedAt();

        if (graceUntil != null && now.isBefore(graceUntil)) {
            return PlatformStatus.GRACE_PERIOD;
        }
        if (limitedUntil != null && now.isBefore(limitedUntil)) {
            return PlatformStatus.EXPIRED_LIMITED;
        }
        if (suspendedUntil != null && now.isBefore(suspendedUntil)) {
            return PlatformStatus.SUSPENDED;
        }
        if (terminatedAt != null && now.isBefore(terminatedAt)) {
            // Masih dalam masa suspended menuju terminasi -> tetap SUSPENDED
            return PlatformStatus.SUSPENDED;
        }
        return PlatformStatus.TERMINATED;
    }

    /**
     * Tentukan billing_day dari tanggal anchor, dibatasi max 28 agar aman di Februari.
     */
    public int resolveBillingDay(LocalDateTime anchor) {
        return Math.min(anchor.getDayOfMonth(), 28);
    }

    /**
     * Aktifkan perusahaan (setelah tagihan dibayar) dan kosongkan boundary cascade.
     */
    public void activate(Perusahaan perusahaan) {
        perusahaan.setStatusPlatform(PlatformStatus.ACTIVE);
        perusahaan.setPlatformGraceUntil(null);
        perusahaan.setPlatformLimitedUntil(null);
        perusahaan.setPlatformSuspendedUntil(null);
        perusahaan.setTerminatedAt(null);
    }
}
