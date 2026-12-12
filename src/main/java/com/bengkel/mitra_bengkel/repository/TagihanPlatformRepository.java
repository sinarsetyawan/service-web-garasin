package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TagihanPlatform;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TagihanPlatformRepository extends JpaRepository<TagihanPlatform, Long> {

    int countByInvoiceNumberStartingWith(String prefix);

    boolean existsByPerusahaanIdAndPeriodeBulanAndPeriodeTahun(
            Long perusahaanId, Integer periodeBulan, Integer periodeTahun);

    List<TagihanPlatform> findByStatusAndJatuhTempoBefore(String status, LocalDate currentDate);

    Optional<TagihanPlatform> findByIdAndPerusahaanId(Long id, Long perusahaanId);

    List<TagihanPlatform> findByPerusahaanIdAndStatusIn(Long perusahaanId, Collection<String> statuses);

    Optional<TagihanPlatform> findByInvoiceNumber(String invoiceNumber);

    Optional<TagihanPlatform> findByIpaymuReference(String ipaymuReference);

    @Query("SELECT t FROM TagihanPlatform t WHERE t.perusahaan.id = :perusahaanId " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND (:periodeBulan IS NULL OR t.periodeBulan = :periodeBulan) " +
           "AND (:periodeTahun IS NULL OR t.periodeTahun = :periodeTahun) " +
           "AND (CAST(:startDate AS timestamp) IS NULL OR t.createdAt >= :startDate) " +
           "AND (CAST(:endDate AS timestamp) IS NULL OR t.createdAt <= :endDate)")
    Page<TagihanPlatform> findAllWithFilter(
            @Param("perusahaanId") Long perusahaanId,
            @Param("status") String status,
            @Param("periodeBulan") Integer periodeBulan,
            @Param("periodeTahun") Integer periodeTahun,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
}
