package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.BookingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingServiceRepository extends JpaRepository<BookingService, Long> {

        @Query("SELECT b FROM BookingService b WHERE b.perusahaan.id = :perusahaanId " +
                        "AND (:status IS NULL OR b.statusBooking = :status) " +
                        "AND (CAST(:startDate AS date) IS NULL OR CAST(b.tanggalBooking AS date) >= :startDate) " +
                        "AND (CAST(:endDate AS date) IS NULL OR CAST(b.tanggalBooking AS date) <= :endDate)")
        Page<BookingService> findAllByPerusahaanIdAndStatus(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("status") String status,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate,
                        Pageable pageable);

        @Query("SELECT b FROM BookingService b WHERE b.perusahaan.id = :perusahaanId " +
                        "AND UPPER(b.kodeBooking) LIKE CONCAT(:kodePrefix, '%') " +
                        "AND (:status IS NULL OR b.statusBooking = :status) " +
                        "AND (CAST(:startDate AS date) IS NULL OR CAST(b.tanggalBooking AS date) >= :startDate) " +
                        "AND (CAST(:endDate AS date) IS NULL OR CAST(b.tanggalBooking AS date) <= :endDate)")
        Page<BookingService> searchByKodeBookingPrefixAndTenantAndStatus(
                        @Param("kodePrefix") String kodePrefix,
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("status") String status,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate,
                        Pageable pageable);

        @Query("SELECT b FROM BookingService b WHERE b.perusahaan.id = :perusahaanId " +
                        "AND (LOWER(b.pelanggan.nama) LIKE LOWER(CONCAT('%', :search, '%')) " +
                        "     OR (b.antrian IS NOT NULL AND LOWER(b.antrian.nomorAntrian) LIKE LOWER(CONCAT('%', :search, '%')))) " +
                        "AND (:status IS NULL OR b.statusBooking = :status) " +
                        "AND (CAST(:startDate AS date) IS NULL OR CAST(b.tanggalBooking AS date) >= :startDate) " +
                        "AND (CAST(:endDate AS date) IS NULL OR CAST(b.tanggalBooking AS date) <= :endDate)")
        Page<BookingService> searchByPelangganOrAntrianAndTenantAndStatus(
                        @Param("search") String search,
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("status") String status,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate,
                        Pageable pageable);

        Optional<BookingService> findByIdAndPerusahaanId(Long id, Long perusahaanId);

        @Query("SELECT b FROM BookingService b WHERE b.kodeBooking = :kode " +
                        "AND b.cabang.id = :cabangId AND b.perusahaan.id = :perusahaanId")
        Optional<BookingService> findByKodeBookingAndCabangIdAndPerusahaanId(
                        @Param("kode") String kode,
                        @Param("cabangId") Long cabangId,
                        @Param("perusahaanId") Long perusahaanId);

        @Query(value = "SELECT CAST(tanggal_booking AS DATE) AS tanggal, " +
                        "       jenis_booking AS channel, " +
                        "       COUNT(*) AS jumlah " +
                        "FROM booking_service " +
                        "WHERE perusahaan_id = :perusahaanId " +
                        "  AND CAST(tanggal_booking AS DATE) >= :startDate " +
                        "  AND CAST(tanggal_booking AS DATE) <= :endDate " +
                        "  AND status_booking NOT IN ('CANCEL', 'NO_SHOW') " +
                        "GROUP BY CAST(tanggal_booking AS DATE), jenis_booking " +
                        "ORDER BY tanggal",
               nativeQuery = true)
        List<Object[]> countDailyByChannel(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("startDate") java.time.LocalDate startDate,
                        @Param("endDate") java.time.LocalDate endDate);

        @Query("SELECT COUNT(b) FROM BookingService b " +
                        "WHERE b.cabang.id = :cabangId " +
                        "AND b.channelBooking = :channel " +
                        "AND b.tanggalBooking >= :startOfDay AND b.tanggalBooking <= :endOfDay " +
                        "AND b.statusBooking NOT IN ('CANCEL', 'NO_SHOW')")
        long countActiveByChannelAndDate(
                        @Param("cabangId") Long cabangId,
                        @Param("channel") String channel,
                        @Param("startOfDay") LocalDateTime startOfDay,
                        @Param("endOfDay") LocalDateTime endOfDay);

        @Query("SELECT COUNT(b) FROM BookingService b " +
                        "WHERE b.cabang.id = :cabangId " +
                        "AND b.channelBooking IN :channels " +
                        "AND b.tanggalBooking >= :startOfDay AND b.tanggalBooking <= :endOfDay " +
                        "AND b.statusBooking NOT IN ('CANCEL', 'NO_SHOW')")
        long countActiveByChannelsAndDate(
                        @Param("cabangId") Long cabangId,
                        @Param("channels") List<String> channels,
                        @Param("startOfDay") LocalDateTime startOfDay,
                        @Param("endOfDay") LocalDateTime endOfDay);

        @Query("SELECT COUNT(b) FROM BookingService b " +
                        "WHERE b.perusahaan.id = :perusahaanId AND b.cabang.id = :cabangId " +
                        "  AND b.tanggalBooking >= :start AND b.tanggalBooking < :end " +
                        "  AND b.statusBooking = :status")
        long countByStatusAndDate(
                        @Param("perusahaanId") Long perusahaanId,
                        @Param("cabangId") Long cabangId,
                        @Param("status") String status,
                        @Param("start") LocalDateTime start,
                        @Param("end") LocalDateTime end);

        /** Booking stale (tanggal sebelum cutoff) — skip jika antrian terkait ON_PROGRESS */
        @Query("SELECT b FROM BookingService b LEFT JOIN b.antrian a " +
                        "WHERE b.tanggalBooking < :cutoff " +
                        "AND b.statusBooking IN :statuses " +
                        "AND (a IS NULL OR a.statusAntrian <> :onProgressStatus)")
        List<BookingService> findStaleForAutoCancel(
                        @Param("cutoff") LocalDateTime cutoff,
                        @Param("statuses") List<String> statuses,
                        @Param("onProgressStatus") String onProgressStatus);
}
