package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.ChannelBooking;
import com.bengkel.mitra_bengkel.dto.kuota.CreateKuotaAntrianRequest;
import com.bengkel.mitra_bengkel.dto.kuota.KuotaAntrianResponse;
import com.bengkel.mitra_bengkel.dto.kuota.UpdateKuotaAntrianRequest;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.KuotaAntrian;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.BookingServiceRepository;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.KuotaAntrianRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class KuotaAntrianService {

    private static final Logger log = LoggerFactory.getLogger(KuotaAntrianService.class);

    private final KuotaAntrianRepository kuotaAntrianRepository;
    private final CabangRepository cabangRepository;
    private final BookingServiceRepository bookingServiceRepository;

    public List<KuotaAntrianResponse> getAllKuota(Long perusahaanId) {
        log.info("Mengambil semua kuota untuk perusahaan: {}", perusahaanId);
        List<KuotaAntrian> list = kuotaAntrianRepository.findAllByPerusahaanId(perusahaanId);
        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public KuotaAntrianResponse saveKuota(CreateKuotaAntrianRequest request, Long perusahaanId, Long userId) {
        log.info("Membuat kuota baru untuk cabang: {}, perusahaan: {}", request.getCabangId(), perusahaanId);

        kuotaAntrianRepository.findByPerusahaanIdAndCabangId(perusahaanId, request.getCabangId())
                .ifPresent(existing -> {
                    throw new BusinessException(
                            "Kuota untuk cabang ini sudah ada. Gunakan update untuk mengubah kuota.");
                });

        Cabang cabang = cabangRepository.findById(request.getCabangId())
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        KuotaAntrian kuota = KuotaAntrian.builder()
                .perusahaan(perusahaan)
                .cabang(cabang)
                .kuotaOnline(request.getKuotaOnline())
                .kuotaWalkin(request.getKuotaWalkin())
                .forceWalkin(request.getForceWalkin() != null ? request.getForceWalkin() : false)
                .createdBy(userId)
                .updatedBy(userId)
                .build();

        KuotaAntrian saved = kuotaAntrianRepository.save(kuota);
        log.info("Kuota ID: {} berhasil dibuat", saved.getId());
        return mapToResponse(saved);
    }

    public Optional<KuotaAntrianResponse> getKuotaForCabang(Long perusahaanId, Long cabangId) {
        log.info("Mengambil kuota untuk cabang: {}, perusahaan: {}", cabangId, perusahaanId);
        return kuotaAntrianRepository.findByPerusahaanIdAndCabangId(perusahaanId, cabangId)
                .map(this::mapToResponse);
    }

    public KuotaAntrianResponse updateKuota(Long id, UpdateKuotaAntrianRequest request, Long perusahaanId, Long cabangId, Long userId) {
        log.info("Mengupdate kuota ID: {}, cabangId: {}", id, cabangId);

        KuotaAntrian kuota;
        if (cabangId != null) {
            kuota = kuotaAntrianRepository.findByIdAndPerusahaanIdAndCabangId(id, perusahaanId, cabangId)
                    .orElseThrow(() -> new ResourceNotFoundException("Kuota tidak ditemukan atau bukan milik cabang ini"));
        } else {
            kuota = kuotaAntrianRepository.findByIdAndPerusahaanId(id, perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException("Kuota tidak ditemukan"));
        }

        kuota.setKuotaOnline(request.getKuotaOnline());
        kuota.setKuotaWalkin(request.getKuotaWalkin());
        if (request.getForceWalkin() != null) {
            kuota.setForceWalkin(request.getForceWalkin());
        }
        kuota.setUpdatedBy(userId);

        KuotaAntrian updated = kuotaAntrianRepository.save(kuota);
        log.info("Kuota ID: {} berhasil diupdate", id);
        return mapToResponse(updated);
    }

    private KuotaAntrianResponse mapToResponse(KuotaAntrian kuota) {
        LocalDate today = LocalDate.now();
        var startOfDay = today.atStartOfDay();
        var endOfDay = today.atTime(LocalTime.MAX);
        Long cabangId = kuota.getCabang() != null ? kuota.getCabang().getId() : null;

        long usageOnline = 0L;
        long usageWalkin = 0L;
        if (cabangId != null) {
            usageOnline = bookingServiceRepository.countActiveByChannelAndDate(
                    cabangId, ChannelBooking.ONLINE, startOfDay, endOfDay);
            usageWalkin = bookingServiceRepository.countActiveByChannelsAndDate(
                    cabangId, List.of(ChannelBooking.WALK_IN, ChannelBooking.FRONTDESK), startOfDay, endOfDay);
        }

        Cabang cabang = kuota.getCabang();
        return KuotaAntrianResponse.builder()
                .id(kuota.getId())
                .cabangId(cabangId)
                .namaCabang(cabang != null ? cabang.getNamaCabang() : null)
                .kodeCabang(cabang != null ? cabang.getKodeCabang() : null)
                .kuotaOnline(kuota.getKuotaOnline())
                .kuotaWalkin(kuota.getKuotaWalkin())
                .forceWalkin(kuota.getForceWalkin())
                .usageOnline(usageOnline)
                .usageWalkin(usageWalkin)
                .createdAt(kuota.getCreatedAt())
                .updatedAt(kuota.getUpdatedAt())
                .build();
    }
}
