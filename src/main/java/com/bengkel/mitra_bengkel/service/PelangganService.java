package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.pelanggan.CreateKendaraanPelangganRequest;
import com.bengkel.mitra_bengkel.dto.pelanggan.CreatePelangganRequest;
import com.bengkel.mitra_bengkel.dto.pelanggan.PelangganResponse;
import com.bengkel.mitra_bengkel.dto.pelanggan.UpdateKendaraanRequest;
import com.bengkel.mitra_bengkel.dto.pelanggan.PelangganLookupResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.entity.Pelanggan;
import com.bengkel.mitra_bengkel.entity.PelangganPerusahaan;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.PelangganRepository;
import com.bengkel.mitra_bengkel.repository.PelangganPerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.repository.TransaksiRepository;
import com.bengkel.mitra_bengkel.repository.KendaraanRepository;
import com.bengkel.mitra_bengkel.repository.DaftarKendaraanRepository;
import com.bengkel.mitra_bengkel.entity.Transaksi;
import com.bengkel.mitra_bengkel.entity.Kendaraan;
import com.bengkel.mitra_bengkel.entity.DaftarKendaraan;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PelangganService {

    private static final Logger log = LoggerFactory.getLogger(PelangganService.class);
    private final PelangganRepository pelangganRepository;
    private final PelangganPerusahaanRepository pelangganPerusahaanRepository;
    private final UserRepository userRepository;
    private final TenantResolver tenantResolver;
    private final TransaksiRepository transaksiRepository;
    private final KendaraanRepository kendaraanRepository;
    private final DaftarKendaraanRepository daftarKendaraanRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    // Charset password sementara: alfanumerik tanpa karakter ambigu (0/O/1/l/I).
    private static final char[] TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789".toCharArray();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(TEMP_PASSWORD_CHARS[SECURE_RANDOM.nextInt(TEMP_PASSWORD_CHARS.length)]);
        }
        return sb.toString();
    }

    /**
     * Mengambil semua pelanggan dengan pagination dan pencarian
     */
    public PaginationResponse<PelangganResponse> getAllPelanggan(int page, int size, String search,
            String membershipStatus, Long currentUserId) {
        // currentUserId is passed as parameter from controller
        if (currentUserId == null) {
            throw new BusinessException("User ID not found in JWT token");
        }

        // Normalisasi filter status keanggotaan: null = semua, "1" = aktif, "0" = nonaktif.
        String statusFilter = normalizeMembershipStatus(membershipStatus);

        // Convert from 1-based to 0-based page indexing for Spring Data
        int zeroBasedPage = Math.max(0, page - 1);

        // Create pageable with sorting by created_at descending
        Pageable pageable = PageRequest.of(zeroBasedPage, PaginationUtil.clampLimit(size), Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Pelanggan> pelangganPage;

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User does not belong to any Perusahaan");
        }

        // Query database with perusahaan_id filtering, optional search & status keanggotaan
        if (search != null && !search.trim().isEmpty()) {
            pelangganPage = pelangganRepository.findByPerusahaanIdAndMembershipStatusAndSearchAll(
                    perusahaanId, statusFilter, search.trim(), pageable);
        } else {
            pelangganPage = pelangganRepository.findByPerusahaanIdAndMembershipStatus(
                    perusahaanId, statusFilter, pageable);
        }

        // Convert entities to response DTOs
        List<PelangganResponse> pelangganResponses = pelangganPage.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        // Enrich membership_status (status keanggotaan pada perusahaan ini) secara batch.
        List<Integer> pelangganIds = pelangganPage.getContent().stream()
                .map(Pelanggan::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
        if (!pelangganIds.isEmpty()) {
            java.util.Map<Long, String> statusByPelangganId = pelangganPerusahaanRepository
                    .findByPerusahaanIdAndPelangganIds(perusahaanId, pelangganIds).stream()
                    .filter(pp -> pp.getPelanggan() != null && pp.getPelanggan().getId() != null)
                    .collect(Collectors.toMap(
                            pp -> pp.getPelanggan().getId().longValue(),
                            PelangganPerusahaan::getStatus,
                            (a, b) -> a));
            pelangganResponses.forEach(r -> r.setMembershipStatus(statusByPelangganId.get(r.getId())));
        }

        // Build pagination info
        PaginationResponse.PaginationInfo paginationInfo = new PaginationResponse.PaginationInfo();
        paginationInfo.setCurrent_page((long) page);
        paginationInfo.setPer_page(size);
        paginationInfo.setTotal(pelangganPage.getTotalElements());
        paginationInfo.setTotal_pages((long) pelangganPage.getTotalPages());
        paginationInfo.setHas_more(pelangganPage.hasNext() ? 1L : 0L);

        PaginationResponse<PelangganResponse> response = PaginationResponse.<PelangganResponse>builder()
                .data(pelangganResponses)
                .currentPage(page)
                .totalPages(pelangganPage.getTotalPages())
                .total(pelangganPage.getTotalElements())
                .totalItems(pelangganPage.getTotalElements())
                .perPage(size)
                .hasNext(pelangganPage.hasNext())
                .hasPrevious(pelangganPage.hasPrevious())
                .pagination(paginationInfo)
                .build();

        log.info("Retrieved {} pelanggan for user {} on page {} with size {}",
                pelangganResponses.size(), currentUserId, page, size);
        return response;
    }

    /**
     * Normalisasi nilai filter status keanggotaan dari request.
     * null/""/"all"/"semua" → null (semua); "1"/"active"/"aktif" → "1"; "0"/"inactive"/"nonaktif" → "0".
     */
    private String normalizeMembershipStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String v = raw.trim().toLowerCase();
        switch (v) {
            case "all":
            case "semua":
                return null;
            case "1":
            case "active":
            case "aktif":
                return "1";
            case "0":
            case "inactive":
            case "nonaktif":
            case "non-aktif":
                return "0";
            default:
                return null;
        }
    }

    /**
     * Convert Pelanggan entity to PelangganResponse DTO
     */
    private PelangganResponse convertToResponse(Pelanggan pelanggan) {
        return PelangganResponse.builder()
                .id(pelanggan.getId() != null ? pelanggan.getId().longValue() : null)
                .namaPelanggan(pelanggan.getNama())
                .email(pelanggan.getEmail())
                .noHp(pelanggan.getNoHp())
                .alamat(pelanggan.getAlamat())
                .status(pelanggan.getStatus())
                .kendaraan(pelanggan.getKendaraan() != null ? pelanggan.getKendaraan().stream()
                        .map(k -> PelangganResponse.KendaraanResponse.builder()
                                .id(k.getId())
                                .nomorPolisi(k.getNomorPolisi())
                                .merk(k.getMerk())
                                .tipe(k.getTipe())
                                .tahun(k.getTahun())
                                .warna(k.getWarna())
                                .nomorRangka(k.getNomorRangka())
                                .nomorMesin(k.getNomorMesin())
                                .kilometerTerakhir(k.getKilometerTerakhir())
                                .daftarKendaraanId(
                                        k.getDaftarKendaraan() != null ? k.getDaftarKendaraan().getId() : null)
                                .status(k.getStatus())
                                .counterServis(k.getCounterServis())
                                .build())
                        .collect(Collectors.toList()) : java.util.Collections.emptyList())
                .tanggalLahir(pelanggan.getTanggalLahir())
                .jenisKelamin(pelanggan.getJenisKelamin())
                .emailVerified(pelanggan.getEmailVerifiedAt() != null)
                .lastLoginAt(pelanggan.getLastLoginAt())
                .createdAt(pelanggan.getCreatedAt())
                .updatedAt(pelanggan.getUpdatedAt())
                .build();
    }

    /**
     * Mengambil pelanggan berdasarkan ID
     */
    public PelangganResponse getPelangganByIdAsync(Long id, Long currentUserId) {
        log.info("Mengambil pelanggan dengan ID: {} untuk user: {}", id, currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User does not belong to any Perusahaan");
        }

        // Find pelanggan by ID and perusahaan_id to ensure user can only access their
        // company's data
        Pelanggan pelanggan = pelangganRepository.findByIdAndPerusahaanId(id.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        return convertToResponse(pelanggan);
    }

    /**
     * Membuat pelanggan baru
     */
    public PelangganResponse createPelangganAsync(CreatePelangganRequest request,
            Long currentUserId) {
        log.info("Membuat pelanggan baru: {} untuk user: {}", request.getNamaPelanggan(), currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        // Find user entity
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Long perusahaanId = perusahaan.getId();

        // Deteksi identitas pelanggan global yang sudah ada (lintas perusahaan)
        Pelanggan existing = findGlobalByEmailOrNoHp(request.getEmail(), request.getNoHp());
        if (existing != null) {
            if (pelangganPerusahaanRepository.existsByPelangganIdAndPerusahaanId(existing.getId(), perusahaanId)) {
                throw new BusinessException("Pelanggan dengan email/no HP ini sudah terdaftar di perusahaan ini");
            }
            // Identitas ada tapi belum jadi anggota perusahaan ini → arahkan ke alur
            // konfirmasi (POST /api/pelanggan/link) agar tidak membuat identitas duplikat.
            throw new BusinessException(
                    "Pelanggan sudah terdaftar (ID: " + existing.getId()
                            + "). Gunakan fitur 'Hubungkan' untuk menambahkannya ke perusahaan ini.");
        }

        // Password sementara untuk login pertama pelanggan (berlaku 1 hari).
        String tempPassword = generateTemporaryPassword();
        LocalDateTime pwdExpired = LocalDateTime.now().plusDays(1);

        // Create new Pelanggan entity (identitas global, tanpa perusahaan)
        Pelanggan pelanggan = Pelanggan.builder()
                .nama(request.getNamaPelanggan())
                .email(request.getEmail())
                .noHp(request.getNoHp())
                .alamat(request.getAlamat())
                .tanggalLahir(request.getTanggalLahir())
                .jenisKelamin(request.getJenisKelamin())
                .password(passwordEncoder.encode(tempPassword))
                .passwordExpiredAt(pwdExpired)
                .createdBy(currentUser.getId())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        // Save to database
        Pelanggan savedPelanggan = pelangganRepository.save(pelanggan);

        // Buat keanggotaan ke perusahaan aktif
        createMembership(savedPelanggan, perusahaan, currentUserId);

        // Create Kendaraan if present in request
        if (request.getKendaraan() != null && !request.getKendaraan().isEmpty()) {
            List<Kendaraan> kendaraanList = request.getKendaraan().stream()
                    .map(kReq -> {
                        DaftarKendaraan daftarKendaraan = null;
                        if (kReq.getDaftarKendaraanId() != null) {
                            daftarKendaraan = daftarKendaraanRepository
                                    .findByIdAndPerusahaanId(kReq.getDaftarKendaraanId(), perusahaanId)
                                    .orElseThrow(() -> new ResourceNotFoundException(
                                            "Daftar Kendaraan tidak ditemukan atau bukan milik perusahaan ini"));
                        }

                        return Kendaraan.builder()
                                .pelanggan(savedPelanggan)
                                .nomorPolisi(kReq.getNomorPolisi())
                                .merk(daftarKendaraan != null ? daftarKendaraan.getMerk() : null)
                                .tipe(daftarKendaraan != null ? daftarKendaraan.getTipe() : null)
                                .tahun(kReq.getTahun())
                                .warna(kReq.getWarna())
                                .nomorRangka(kReq.getNomorRangka())
                                .nomorMesin(kReq.getNomorMesin())
                                .kilometerTerakhir(
                                        kReq.getKilometerTerakhir() != null ? kReq.getKilometerTerakhir() : 0)
                                .daftarKendaraan(daftarKendaraan)
                                .perusahaan(tenantResolver.requireCurrentPerusahaan())
                                .status("1")
                                .counterServis(0)
                                .createdBy(currentUserId)
                                .createdAt(LocalDateTime.now())
                                .build();
                    })
                    .collect(Collectors.toList());

            kendaraanRepository.saveAll(kendaraanList);
            savedPelanggan.setKendaraan(kendaraanList);
        }

        // Kirim password sementara via email bila email tersedia.
        if (savedPelanggan.getEmail() != null && !savedPelanggan.getEmail().isBlank()) {
            emailService.sendTemporaryPasswordEmail(
                    savedPelanggan.getEmail(), savedPelanggan.getNama(), tempPassword, pwdExpired);
        }

        log.info("Pelanggan baru berhasil dibuat dengan ID: {}", savedPelanggan.getId());

        // Surface password sementara sekali (hanya pada response create) untuk ditampilkan di dashboard.
        PelangganResponse response = convertToResponse(savedPelanggan);
        response.setTemporaryPassword(tempPassword);
        response.setPasswordExpiredAt(pwdExpired);
        return response;
    }

    /**
     * Mengupdate pelanggan berdasarkan ID
     */
    public PelangganResponse updatePelangganAsync(Long id, CreatePelangganRequest request,
            Long currentUserId) {
        log.info("Mengupdate pelanggan dengan ID: {} untuk user: {}", id, currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User does not belong to any Perusahaan");
        }

        // Find existing pelanggan by ID and perusahaan_id
        Pelanggan existingPelanggan = pelangganRepository.findByIdAndPerusahaanId(id.intValue(),
                perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        // Email hanya boleh diubah oleh SuperAdmin. Untuk role lain, email lama dipertahankan.
        boolean canEditEmail = JwtContext.hasRole("SuperAdmin");

        // Validasi duplikat email secara global (identitas pelanggan kini lintas
        // perusahaan; kecuali diri sendiri) — hanya saat email boleh diubah
        if (canEditEmail && request.getEmail() != null && !request.getEmail().isBlank()) {
            if (pelangganRepository.existsByEmailGlobalExcludingId(request.getEmail(), id.intValue())) {
                throw new BusinessException(
                        "Email '" + request.getEmail() + "' sudah digunakan oleh pelanggan lain");
            }
        }

        // Validasi duplikat noHp secara global (kecuali diri sendiri)
        if (request.getNoHp() != null && !request.getNoHp().isBlank()) {
            if (pelangganRepository.existsByNoHpGlobalExcludingId(request.getNoHp(), id.intValue())) {
                throw new BusinessException(
                        "No HP '" + request.getNoHp() + "' sudah digunakan oleh pelanggan lain");
            }
        }

        // Update pelanggan fields
        existingPelanggan.setNama(request.getNamaPelanggan());
        if (canEditEmail) {
            existingPelanggan.setEmail(request.getEmail());
        }
        existingPelanggan.setNoHp(request.getNoHp());
        existingPelanggan.setAlamat(request.getAlamat());
        existingPelanggan.setTanggalLahir(request.getTanggalLahir());
        existingPelanggan.setJenisKelamin(request.getJenisKelamin());
        existingPelanggan.setUpdatedAt(LocalDateTime.now());

        // Save updated pelanggan
        Pelanggan updatedPelanggan = pelangganRepository.save(existingPelanggan);

        log.info("Pelanggan dengan ID {} berhasil diupdate", id);
        return convertToResponse(updatedPelanggan);
    }

    /**
     * Menghapus pelanggan berdasarkan ID
     */
    public Boolean deletePelangganAsync(Long id, Long currentUserId) {
        log.info("Menghapus pelanggan dengan ID: {} untuk user: {}", id, currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User does not belong to any Perusahaan");
        }

        // Nonaktifkan KEANGGOTAAN pada perusahaan aktif saja — identitas global tetap
        // hidup untuk perusahaan lain.
        PelangganPerusahaan membership = pelangganPerusahaanRepository
                .findByPelangganIdAndPerusahaanId(id.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        membership.setStatus("0");
        membership.setLeftAt(LocalDateTime.now());
        pelangganPerusahaanRepository.save(membership);

        log.info("Keanggotaan pelanggan ID {} pada perusahaan {} berhasil dinonaktifkan", id, perusahaanId);
        return true;
    }

    /**
     * Mengaktifkan kembali keanggotaan pelanggan yang dinonaktifkan pada perusahaan aktif.
     */
    public PelangganResponse activatePelangganMembership(Long id, Long currentUserId) {
        log.info("Mengaktifkan kembali pelanggan ID: {} untuk user: {}", id, currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User does not belong to any Perusahaan");
        }

        PelangganPerusahaan membership = pelangganPerusahaanRepository
                .findByPelangganIdAndPerusahaanId(id.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        if ("1".equals(membership.getStatus())) {
            throw new BusinessException("Pelanggan sudah aktif");
        }

        reactivateMembership(membership);

        Pelanggan pelanggan = pelangganRepository.findById(id.intValue())
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        log.info("Keanggotaan pelanggan ID {} pada perusahaan {} berhasil diaktifkan kembali", id, perusahaanId);
        return convertToResponse(pelanggan);
    }

    /**
     * Mencari pelanggan berdasarkan keyword
     */
    public List<PelangganResponse> searchPelangganAsync(String keyword, Long currentUserId) {
        log.info("Mencari pelanggan dengan keyword: {} untuk user: {}", keyword, currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User does not belong to any Perusahaan");
        }

        // Search pelanggan by keyword and perusahaan_id
        List<Pelanggan> pelangganList;
        if (keyword != null && !keyword.trim().isEmpty()) {
            pelangganList = pelangganRepository.searchByPerusahaanIdAndKeyword(perusahaanId, keyword.trim());
        } else {
            pelangganList = pelangganRepository.findByPerusahaanId(perusahaanId);
        }

        // Convert to response DTOs
        List<PelangganResponse> pelangganResponses = pelangganList.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        log.info("Found {} pelanggan for keyword '{}' and user {}", pelangganResponses.size(), keyword,
                currentUserId);
        return pelangganResponses;
    }

    /**
     * Mengambil riwayat transaksi pelanggan dengan pagination + filter
     */
    public PaginationResponse<PelangganResponse.RiwayatTransaksiResponse> getRiwayatTransaksiAsync(
            Long pelangganId, int page, int perPage, String search, String startDate, String endDate,
            Long currentUserId) {
        log.info(
                "Mengambil riwayat transaksi pelanggan ID: {} - page: {}, perPage: {}, search: {}, startDate: {}, endDate: {}",
                pelangganId, page, perPage, search, startDate, endDate);

        Long perusahaanId = resolvePerusahaanId(currentUserId);

        LocalDateTime startDateTime = parseStartDate(startDate);
        LocalDateTime endDateTime = parseEndDate(endDate);
        if (startDateTime != null && endDateTime != null && startDateTime.isAfter(endDateTime)) {
            throw new BusinessException("startDate tidak boleh lebih besar dari endDate");
        }

        // Prefix search (keyword%) agar bisa memanfaatkan index B-tree (tidak full scan)
        String searchParam = (search != null && !search.trim().isEmpty()) ? search.trim() + "%" : null;

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<Transaksi> transaksiPage = transaksiRepository.findHistoriByPelangganWithPagination(
                perusahaanId, pelangganId.intValue(), searchParam, startDateTime, endDateTime, pageable);

        List<PelangganResponse.RiwayatTransaksiResponse> data = transaksiPage.getContent().stream()
                .map(this::mapToRiwayatResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<PelangganResponse.RiwayatTransaksiResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(transaksiPage.getTotalElements())
                .totalPages(transaksiPage.getTotalPages())
                .hasNext(transaksiPage.hasNext())
                .hasPrevious(transaksiPage.hasPrevious())
                .build();
    }

    /**
     * Mengambil detail transaksi (histori service) lengkap dengan transaksi layanan
     * & barang
     */
    public PelangganResponse.HistoriServiceDetailResponse getHistoriServiceDetail(Long transaksiId,
            Long currentUserId) {
        log.info("Mengambil detail histori service transaksi ID: {} oleh user ID: {}", transaksiId, currentUserId);

        Long perusahaanId = resolvePerusahaanId(currentUserId);

        Transaksi t = transaksiRepository.findById(transaksiId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if (t.getPerusahaan() == null || !perusahaanId.equals(t.getPerusahaan().getId())) {
            throw new ResourceNotFoundException("Transaksi tidak ditemukan");
        }

        String nomorPolisi = t.getKendaraan() != null ? t.getKendaraan().getNomorPolisi() : null;
        String merk = null;
        String tipe = null;
        if (t.getKendaraan() != null && t.getKendaraan().getDaftarKendaraan() != null) {
            merk = t.getKendaraan().getDaftarKendaraan().getMerk();
            tipe = t.getKendaraan().getDaftarKendaraan().getTipe();
        }

        List<PelangganResponse.TransaksiLayananDetailResponse> layananList = t.getTransaksiLayananList() == null
                ? java.util.Collections.emptyList()
                : t.getTransaksiLayananList().stream()
                        .map(tl -> PelangganResponse.TransaksiLayananDetailResponse.builder()
                                .id(tl.getId())
                                .namaLayanan(tl.getNamaLayananSnapshot())
                                .hargaLayanan(tl.getHargaLayananSnapshot())
                                .namaMekanik(tl.getMekanik() != null && tl.getMekanik().getUser() != null ? tl.getMekanik().getUser().getNama() : null)
                                .keterangan(tl.getKeterangan())
                                .build())
                        .collect(Collectors.toList());

        List<PelangganResponse.TransaksiBarangDetailResponse> barangList = t.getTransaksiBarangList() == null
                ? java.util.Collections.emptyList()
                : t.getTransaksiBarangList().stream()
                        .map(tb -> PelangganResponse.TransaksiBarangDetailResponse.builder()
                                .id(tb.getId())
                                .namaBarang(tb.getNamaBarangSnapshot() != null
                                        ? tb.getNamaBarangSnapshot()
                                        : tb.getNamaBarang())
                                .kodeBarang(tb.getKodeBarang())
                                .satuan(tb.getSatuan())
                                .jumlah(tb.getJumlah())
                                .hargaSatuan(tb.getHargaBarangSnapshot())
                                .subtotal(tb.getSubtotal())
                                .build())
                        .collect(Collectors.toList());

        return PelangganResponse.HistoriServiceDetailResponse.builder()
                .id(t.getId())
                .kodeTransaksi(t.getKodeTransaksi())
                .tanggalServis(t.getTanggalServis() != null ? t.getTanggalServis().toString()
                        : (t.getCreatedAt() != null ? t.getCreatedAt().toString() : null))
                .nomorPolisi(nomorPolisi)
                .merkKendaraan(merk)
                .tipeKendaraan(tipe)
                .kmServis(t.getKmServis())
                .keluhan(t.getKeluhan())
                .keterangan(t.getKeterangan())
                .subtotalLayanan(t.getSubtotalLayanan())
                .subtotalBarang(t.getSubtotalBarang())
                .diskon(t.getDiskon())
                .diskonPersen(t.getDiskonPersen())
                .promoId(t.getPromoId())
                .promoKode(t.getPromoKode())
                .promoNama(t.getPromoNama())
                .nominalPromo(t.getNominalPromo())
                .feePlatform(t.getFeePlatform())
                .pajakPersen(t.getPajakPersen())
                .nilaiPajak(t.getNilaiPajak())
                .totalBiaya(t.getTotalBiaya())
                .finalTotalBiaya(t.getFinalTotalBiaya())
                .pembulatan(t.getPembulatan())
                .metodeBayar(t.getMetodeBayar())
                .nominalDiterima(t.getNominalDiterima())
                .kembalian(t.getKembalian())
                .statusServis(t.getStatusServis())
                .statusPembayaran(t.getStatusPembayaran())
                .transaksiLayanan(layananList)
                .transaksiBarang(barangList)
                .build();
    }

    private PelangganResponse.RiwayatTransaksiResponse mapToRiwayatResponse(Transaksi t) {
        boolean hasLayanan = t.getSubtotalLayanan() != null && t.getSubtotalLayanan().doubleValue() > 0;
        boolean hasBarang = t.getSubtotalBarang() != null && t.getSubtotalBarang().doubleValue() > 0;
        String jenis = "Lainnya";
        if (hasLayanan && hasBarang) {
            jenis = "Service & Penjualan";
        } else if (hasLayanan) {
            jenis = "Service";
        } else if (hasBarang) {
            jenis = "Penjualan Barang";
        }

        String tanggal = null;
        if (t.getTanggalServis() != null) {
            tanggal = t.getTanggalServis().toString();
        } else if (t.getCreatedAt() != null) {
            tanggal = t.getCreatedAt().toString();
        }

        String nomorPolisi = t.getKendaraan() != null ? t.getKendaraan().getNomorPolisi() : null;

        return PelangganResponse.RiwayatTransaksiResponse.builder()
                .id(t.getId())
                .kodeTransaksi(t.getKodeTransaksi())
                .tanggalTransaksi(tanggal)
                .jenisTransaksi(jenis)
                .totalBiaya(t.getTotalBiaya() != null ? t.getTotalBiaya().doubleValue() : 0.0)
                .statusServis(t.getStatusServis())
                .statusPembayaran(t.getStatusPembayaran())
                .nomorPolisi(nomorPolisi)
                .keluhan(t.getKeluhan())
                .metodeBayar(t.getMetodeBayar())
                .build();
    }

    private Long resolvePerusahaanId(Long currentUserId) {
        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        return perusahaanId;
    }

    private LocalDateTime parseStartDate(String startDate) {
        if (startDate == null || startDate.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_DATE).atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new BusinessException("Format startDate tidak valid. Gunakan format: yyyy-MM-dd");
        }
    }

    private LocalDateTime parseEndDate(String endDate) {
        if (endDate == null || endDate.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_DATE).atTime(LocalTime.MAX);
        } catch (DateTimeParseException e) {
            throw new BusinessException("Format endDate tidak valid. Gunakan format: yyyy-MM-dd");
        }
    }

    // =========================================================
    // IDENTITAS GLOBAL & KEANGGOTAAN (LINTAS PERUSAHAAN)
    // =========================================================

    /**
     * Deteksi identitas pelanggan global saat operator mengetik email/no_hp.
     * Dipakai frontend untuk menampilkan data existing sebelum dikonfirmasi.
     */
    public PelangganLookupResponse lookup(String email, String noHp, Long currentUserId) {
        Long perusahaanId = resolvePerusahaanId(currentUserId);

        Pelanggan existing = findGlobalByEmailOrNoHp(email, noHp);
        if (existing == null) {
            return PelangganLookupResponse.builder().ditemukan(false).build();
        }

        boolean sudahAnggota = pelangganPerusahaanRepository
                .existsByPelangganIdAndPerusahaanId(existing.getId(), perusahaanId);

        return PelangganLookupResponse.builder()
                .ditemukan(true)
                .pelangganId(existing.getId().longValue())
                .namaPelanggan(existing.getNama())
                .email(existing.getEmail())
                .noHp(existing.getNoHp())
                .alamat(existing.getAlamat())
                .sudahTerdaftarDiPerusahaanIni(sudahAnggota)
                .build();
    }

    /**
     * Menautkan identitas pelanggan global yang sudah ada ke perusahaan aktif
     * (dipanggil setelah operator mengonfirmasi hasil lookup).
     */
    public PelangganResponse linkPelanggan(Long pelangganId, Long currentUserId) {
        log.info("Menautkan pelanggan ID: {} ke perusahaan aktif oleh user: {}", pelangganId, currentUserId);

        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();

        Pelanggan pelanggan = pelangganRepository.findById(pelangganId.intValue())
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        var existingMembership = pelangganPerusahaanRepository
                .findByPelangganIdAndPerusahaanId(pelanggan.getId(), perusahaan.getId());

        if (existingMembership.isPresent()) {
            PelangganPerusahaan membership = existingMembership.get();
            if ("1".equals(membership.getStatus())) {
                throw new BusinessException("Pelanggan sudah terdaftar di perusahaan ini");
            }
            reactivateMembership(membership);
        } else {
            createMembership(pelanggan, perusahaan, currentUserId);
        }

        log.info("Pelanggan ID {} berhasil ditautkan ke perusahaan {}", pelangganId, perusahaan.getId());
        return convertToResponse(pelanggan);
    }

    /**
     * Mencari identitas pelanggan global berdasarkan email lalu no_hp.
     * Mengembalikan null bila tidak ada.
     */
    private Pelanggan findGlobalByEmailOrNoHp(String email, String noHp) {
        if (email != null && !email.isBlank()) {
            List<Pelanggan> byEmail = pelangganRepository.findByEmailIgnoreCaseList(email.trim());
            if (!byEmail.isEmpty()) {
                return byEmail.get(0);
            }
        }
        if (noHp != null && !noHp.isBlank()) {
            List<Pelanggan> byNoHp = pelangganRepository.findByNoHpList(noHp.trim());
            if (!byNoHp.isEmpty()) {
                return byNoHp.get(0);
            }
        }
        return null;
    }

    /**
     * Membuat baris keanggotaan pelanggan pada sebuah perusahaan.
     */
    private void createMembership(Pelanggan pelanggan, Perusahaan perusahaan, Long currentUserId) {
        PelangganPerusahaan membership = PelangganPerusahaan.builder()
                .pelanggan(pelanggan)
                .perusahaan(perusahaan)
                .status("1")
                .joinedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .createdBy(currentUserId)
                .build();
        pelangganPerusahaanRepository.save(membership);
    }

    private void reactivateMembership(PelangganPerusahaan membership) {
        membership.setStatus("1");
        membership.setLeftAt(null);
        membership.setJoinedAt(LocalDateTime.now());
        membership.setUpdatedAt(LocalDateTime.now());
        pelangganPerusahaanRepository.save(membership);
    }

    // =========================================================
    // KENDARAAN MANAGEMENT
    // =========================================================

    /**
     * Menambahkan kendaraan baru ke pelanggan yang sudah ada
     */
    public PelangganResponse.KendaraanResponse addKendaraan(Long pelangganId,
            CreateKendaraanPelangganRequest request, Long currentUserId) {
        log.info("Menambah kendaraan untuk pelanggan ID: {} oleh user: {}", pelangganId, currentUserId);

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User tidak terdaftar di perusahaan manapun");
        }

        Pelanggan pelanggan = pelangganRepository.findByIdAndPerusahaanId(pelangganId.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        DaftarKendaraan daftarKendaraan = null;
        if (request.getDaftarKendaraanId() != null) {
            daftarKendaraan = daftarKendaraanRepository
                    .findByIdAndPerusahaanId(request.getDaftarKendaraanId(), perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Daftar Kendaraan tidak ditemukan atau bukan milik perusahaan ini"));
        }

        Kendaraan kendaraan = Kendaraan.builder()
                .pelanggan(pelanggan)
                .nomorPolisi(request.getNomorPolisi())
                .merk(daftarKendaraan != null ? daftarKendaraan.getMerk() : null)
                .tipe(daftarKendaraan != null ? daftarKendaraan.getTipe() : null)
                .tahun(request.getTahun())
                .warna(request.getWarna())
                .nomorRangka(request.getNomorRangka())
                .nomorMesin(request.getNomorMesin())
                .kilometerTerakhir(request.getKilometerTerakhir() != null ? request.getKilometerTerakhir() : 0)
                .daftarKendaraan(daftarKendaraan)
                .perusahaan(tenantResolver.requireCurrentPerusahaan())
                .status("1")
                .counterServis(0)
                .createdBy(currentUserId)
                .createdAt(LocalDateTime.now())
                .build();

        Kendaraan saved = kendaraanRepository.save(kendaraan);
        log.info("Kendaraan berhasil ditambahkan dengan ID: {} untuk pelanggan ID: {}", saved.getId(), pelangganId);

        return PelangganResponse.KendaraanResponse.builder()
                .id(saved.getId())
                .nomorPolisi(saved.getNomorPolisi())
                .merk(saved.getMerk())
                .tipe(saved.getTipe())
                .tahun(saved.getTahun())
                .warna(saved.getWarna())
                .nomorRangka(saved.getNomorRangka())
                .nomorMesin(saved.getNomorMesin())
                .kilometerTerakhir(saved.getKilometerTerakhir())
                .daftarKendaraanId(saved.getDaftarKendaraan() != null ? saved.getDaftarKendaraan().getId() : null)
                .status(saved.getStatus())
                .counterServis(saved.getCounterServis())
                .build();
    }

    /**
     * Mengupdate data kendaraan pelanggan
     */
    public PelangganResponse.KendaraanResponse updateKendaraan(Long pelangganId, Long kendaraanId,
            UpdateKendaraanRequest request, Long currentUserId) {
        log.info("Mengupdate kendaraan ID: {} untuk pelanggan ID: {} oleh user: {}", kendaraanId, pelangganId,
                currentUserId);

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User tidak terdaftar di perusahaan manapun");
        }

        // Pastikan pelanggan milik perusahaan ini
        pelangganRepository.findByIdAndPerusahaanId(pelangganId.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        Perusahaan perusahaan = tenantResolver.requireCurrentPerusahaan();
        Kendaraan kendaraan = findKendaraanOwnedByPelanggan(kendaraanId, pelangganId.intValue());
        reassignKendaraanToCurrentTenant(kendaraan, perusahaan);

        // Update DaftarKendaraan jika ada perubahan
        if (request.getDaftarKendaraanId() != null) {
            DaftarKendaraan daftarKendaraan = daftarKendaraanRepository
                    .findByIdAndPerusahaanId(request.getDaftarKendaraanId(), perusahaanId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Daftar Kendaraan tidak ditemukan atau bukan milik perusahaan ini"));
            kendaraan.setDaftarKendaraan(daftarKendaraan);
            kendaraan.setMerk(daftarKendaraan.getMerk());
            kendaraan.setTipe(daftarKendaraan.getTipe());
        }

        kendaraan.setNomorPolisi(request.getNomorPolisi());
        if (request.getTahun() != null)
            kendaraan.setTahun(request.getTahun());
        if (request.getWarna() != null)
            kendaraan.setWarna(request.getWarna());
        if (request.getNomorRangka() != null)
            kendaraan.setNomorRangka(request.getNomorRangka());
        if (request.getNomorMesin() != null)
            kendaraan.setNomorMesin(request.getNomorMesin());
        if (request.getKilometerTerakhir() != null)
            kendaraan.setKilometerTerakhir(request.getKilometerTerakhir());

        Kendaraan updated = kendaraanRepository.save(kendaraan);
        log.info("Kendaraan ID: {} berhasil diupdate", kendaraanId);

        return PelangganResponse.KendaraanResponse.builder()
                .id(updated.getId())
                .nomorPolisi(updated.getNomorPolisi())
                .merk(updated.getMerk())
                .tipe(updated.getTipe())
                .tahun(updated.getTahun())
                .warna(updated.getWarna())
                .nomorRangka(updated.getNomorRangka())
                .nomorMesin(updated.getNomorMesin())
                .kilometerTerakhir(updated.getKilometerTerakhir())
                .daftarKendaraanId(updated.getDaftarKendaraan() != null ? updated.getDaftarKendaraan().getId() : null)
                .status(updated.getStatus())
                .counterServis(updated.getCounterServis())
                .build();
    }

    /**
     * Menghapus kendaraan dari pelanggan. Mengembalikan pesan sukses sesuai tipe
     * operasi (nonaktif vs hapus permanen).
     */
    public String deleteKendaraan(Long pelangganId, Long kendaraanId, Long currentUserId) {
        log.info("Menghapus kendaraan ID: {} untuk pelanggan ID: {} oleh user: {}", kendaraanId, pelangganId,
                currentUserId);

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User tidak terdaftar di perusahaan manapun");
        }

        // Pastikan pelanggan milik perusahaan ini
        pelangganRepository.findByIdAndPerusahaanId(pelangganId.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        Kendaraan kendaraan = findKendaraanOwnedByPelanggan(kendaraanId, pelangganId.intValue());

        // Jika kendaraan sudah pernah digunakan (counterServis > 0), lakukan soft
        // delete
        if (kendaraan.getCounterServis() != null && kendaraan.getCounterServis() > 0) {
            kendaraan.setStatus("0");
            kendaraanRepository.save(kendaraan);
            log.info("Kendaraan ID: {} dinonaktifkan (soft delete) karena memiliki {} riwayat servis",
                    kendaraanId, kendaraan.getCounterServis());
            return "Berhasil menonaktifkan kendaraan";
        }

        kendaraanRepository.delete(kendaraan);
        log.info("Kendaraan ID: {} berhasil dihapus (hard delete)", kendaraanId);
        return "Berhasil menghapus kendaraan";
    }

    /**
     * Mengaktifkan kembali kendaraan yang dinonaktifkan (soft delete).
     */
    public PelangganResponse.KendaraanResponse activateKendaraan(Long pelangganId, Long kendaraanId,
            Long currentUserId) {
        log.info("Mengaktifkan kendaraan ID: {} untuk pelanggan ID: {} oleh user: {}", kendaraanId, pelangganId,
                currentUserId);

        userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
        Long perusahaanId = tenantResolver.requireCurrentPerusahaan().getId();
        if (perusahaanId == null) {
            throw new BusinessException("User tidak terdaftar di perusahaan manapun");
        }

        pelangganRepository.findByIdAndPerusahaanId(pelangganId.intValue(), perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));

        Kendaraan kendaraan = findKendaraanOwnedByPelanggan(kendaraanId, pelangganId.intValue());

        boolean isSoftDeleted = "0".equals(kendaraan.getStatus())
                && kendaraan.getCounterServis() != null
                && kendaraan.getCounterServis() > 0;
        if (!isSoftDeleted) {
            throw new BusinessException("Kendaraan tidak dalam status nonaktif");
        }

        kendaraan.setStatus("1");
        Kendaraan updated = kendaraanRepository.save(kendaraan);
        log.info("Kendaraan ID: {} berhasil diaktifkan kembali", kendaraanId);

        return PelangganResponse.KendaraanResponse.builder()
                .id(updated.getId())
                .nomorPolisi(updated.getNomorPolisi())
                .merk(updated.getMerk())
                .tipe(updated.getTipe())
                .tahun(updated.getTahun())
                .warna(updated.getWarna())
                .nomorRangka(updated.getNomorRangka())
                .nomorMesin(updated.getNomorMesin())
                .kilometerTerakhir(updated.getKilometerTerakhir())
                .daftarKendaraanId(updated.getDaftarKendaraan() != null ? updated.getDaftarKendaraan().getId() : null)
                .status(updated.getStatus())
                .counterServis(updated.getCounterServis())
                .build();
    }

    /**
     * Resolves a vehicle owned by the given customer (pelanggan-scoped, not tenant-scoped).
     */
    private Kendaraan findKendaraanOwnedByPelanggan(Long kendaraanId, Integer pelangganId) {
        return kendaraanRepository.findByIdAndPelangganId(kendaraanId, pelangganId)
                .orElseThrow(() -> new ResourceNotFoundException("Kendaraan tidak ditemukan"));
    }

    /**
     * Aligns operational tenant scope when a linked customer updates a vehicle that
     * was originally registered under another bengkel. Safe: transaksi history uses
     * its own perusahaan_id and FK kendaraan_id → kendaraan.id.
     */
    private void reassignKendaraanToCurrentTenant(Kendaraan kendaraan, Perusahaan perusahaan) {
        if (kendaraan.getPerusahaan() == null
                || !perusahaan.getId().equals(kendaraan.getPerusahaan().getId())) {
            log.info("Reassign kendaraan ID {} ke perusahaan ID {}", kendaraan.getId(), perusahaan.getId());
            kendaraan.setPerusahaan(perusahaan);
        }
    }

}
