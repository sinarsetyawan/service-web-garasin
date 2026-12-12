package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.mekanik.MekanikResponse;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Mekanik;
import com.bengkel.mitra_bengkel.entity.MekanikCabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.repository.MekanikCabangRepository;
import com.bengkel.mitra_bengkel.repository.MekanikRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mekanik kini adalah profil profesi dari akun {@link User} ber-role Mekanik.
 * Pembuatan/perubahan dilakukan lewat UserManagementService (halaman user/cabang);
 * service ini hanya mengelola profil (kode/spesialisasi/pengalaman) + penempatan
 * cabang ({@code mekanik_cabang}) dan menyediakan daftar mekanik aktif per cabang
 * untuk dropdown transaksi.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MekanikService {

    private static final Logger log = LoggerFactory.getLogger(MekanikService.class);
    private final MekanikRepository mekanikRepository;
    private final MekanikCabangRepository mekanikCabangRepository;

    /**
     * Mengambil mekanik aktif yang ditempatkan pada cabang tertentu.
     * Dipakai oleh transaksi service kendaraan agar dropdown mekanik terfilter cabang.
     */
    public List<MekanikResponse> getAktifByCabang(Long perusahaanId, Long cabangId) {
        return mekanikRepository.findAktifByCabang(perusahaanId, cabangId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /** Kode mekanik berikutnya untuk sebuah tenant, format MKxxxx. */
    private String generateKodeMekanik(Long perusahaanId) {
        Long maxNumber = mekanikRepository.findMaxKodeMekanikNumberByPerusahaanId(perusahaanId);
        Long nextNumber = (maxNumber != null) ? maxNumber + 1 : 1L;
        return String.format("MK%04d", nextNumber);
    }

    /**
     * Menautkan (atau membuat) profil mekanik untuk sebuah akun user ber-role Mekanik.
     * Dipanggil dari UserManagementService saat create/update user. Profil bersifat
     * 1-1 dengan user; penempatan cabang disinkronkan ke daftar cabang terpilih.
     */
    public Mekanik linkOrCreateForUser(User user, String spesialisasi, String pengalaman,
            List<Long> cabangIds, Long perusahaanId) {
        Mekanik mekanik = mekanikRepository.findByUserId(user.getId()).orElse(null);

        if (mekanik == null) {
            mekanik = new Mekanik();
            mekanik.setKodeMekanik(generateKodeMekanik(perusahaanId));
            mekanik.setUser(user);
            mekanik.setCreatedBy(user.getId());
            Perusahaan perusahaan = new Perusahaan();
            perusahaan.setId(perusahaanId);
            mekanik.setPerusahaan(perusahaan);
        } else {
            mekanik.setUpdatedBy(user.getId());
        }
        mekanik.setSpesialisasi(spesialisasi);
        mekanik.setPengalaman(pengalaman);

        Mekanik saved = mekanikRepository.save(mekanik);
        syncMembership(saved, cabangIds, perusahaanId, user.getId());
        log.info("Profil mekanik tersimpan: userId={}, mekanikId={}", user.getId(), saved.getId());
        return saved;
    }

    /**
     * Sinkronkan penempatan mekanik dengan daftar cabang terpilih.
     * Cabang baru -> dibuat (atau diaktifkan kembali) dengan status '1';
     * cabang yang dihapus dari daftar -> status '0' + leftAt.
     */
    private void syncMembership(Mekanik mekanik, List<Long> cabangIds, Long perusahaanId, Long userId) {
        if (cabangIds == null) {
            return;
        }
        Set<Long> desired = new HashSet<>(cabangIds);
        List<MekanikCabang> existing = mekanikCabangRepository.findByMekanikId(mekanik.getId());
        Set<Long> existingCabangIds = new HashSet<>();

        LocalDateTime now = LocalDateTime.now();
        List<MekanikCabang> toSave = new ArrayList<>();

        for (MekanikCabang mc : existing) {
            Long cabangId = mc.getCabang().getId();
            existingCabangIds.add(cabangId);
            if (desired.contains(cabangId)) {
                if (!"1".equals(mc.getStatus())) {
                    mc.setStatus("1");
                    mc.setLeftAt(null);
                    toSave.add(mc);
                }
            } else if ("1".equals(mc.getStatus())) {
                mc.setStatus("0");
                mc.setLeftAt(now);
                toSave.add(mc);
            }
        }

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);

        for (Long cabangId : desired) {
            if (!existingCabangIds.contains(cabangId)) {
                Cabang cabang = new Cabang();
                cabang.setId(cabangId);
                toSave.add(MekanikCabang.builder()
                        .mekanik(mekanik)
                        .cabang(cabang)
                        .perusahaan(perusahaan)
                        .status("1")
                        .joinedAt(now)
                        .createdAt(now)
                        .updatedAt(now)
                        .createdBy(userId)
                        .build());
            }
        }

        if (!toSave.isEmpty()) {
            mekanikCabangRepository.saveAll(toSave);
        }
    }

    private MekanikResponse mapToResponse(Mekanik mekanik) {
        List<Long> cabangIds = mekanikCabangRepository.findByMekanikId(mekanik.getId()).stream()
                .filter(mc -> "1".equals(mc.getStatus()))
                .map(mc -> mc.getCabang().getId())
                .collect(Collectors.toList());

        User u = mekanik.getUser();
        return MekanikResponse.builder()
                .id(mekanik.getId())
                .kodeMekanik(mekanik.getKodeMekanik())
                .nama(u != null ? u.getNama() : null)
                .noHp(u != null ? u.getNoTelepon() : null)
                .email(u != null ? u.getEmail() : null)
                .alamat(u != null ? u.getAlamat() : null)
                .spesialisasi(mekanik.getSpesialisasi())
                .pengalaman(mekanik.getPengalaman())
                .status("1")
                .createdAt(mekanik.getCreatedAt())
                .updatedAt(mekanik.getUpdatedAt())
                .cabangIds(cabangIds)
                .build();
    }
}
