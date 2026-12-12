package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.constant.PlatformStatus;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.perusahaan.CreatePerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.perusahaan.PerusahaanResponse;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.entity.UserPerusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import com.bengkel.mitra_bengkel.repository.UserPerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PerusahaanService {

    private static final Logger log = LoggerFactory.getLogger(PerusahaanService.class);

    private final PerusahaanRepository perusahaanRepository;
    private final UserRepository userRepository;
    private final UserPerusahaanRepository userPerusahaanRepository;
    private final RoleRepository roleRepository;
    private final TenantResolver tenantResolver;
    private final LogoStorageService logoStorage;
    private final PlatformLifecycleService platformLifecycleService;
    private final TagihanPlatformService tagihanPlatformService;

    private static final DateTimeFormatter LOGO_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /**
     * Terapkan logo dari request ke entity.
     * - null           : tidak ada perubahan
     * - blank ("")     : hapus logo (file + field)
     * - data URL base64: konversi ke WebP, simpan path
     * - selain itu     : dianggap path lama yang dikirim balik, biarkan
     */
    private void applyLogo(Perusahaan p, String incoming) {
        if (incoming == null) return;
        if (incoming.isBlank()) {
            logoStorage.delete(p.getLogo());
            p.setLogo(null);
            return;
        }
        if (incoming.startsWith("data:")) {
            String code = (p.getKodeLangganan() != null && !p.getKodeLangganan().isBlank())
                    ? p.getKodeLangganan()
                    : ("p" + p.getId());
            // Pakai timestamp SAAT upload (bukan createdAt) supaya nama file berubah tiap
            // ganti logo → URL baru → cache browser otomatis ter-bust. File lama dihapus.
            String baseName = code + "-" + LocalDateTime.now().format(LOGO_TS);
            logoStorage.delete(p.getLogo());
            p.setLogo(logoStorage.storeWebp(incoming, baseName));
        }
        // else: sudah berupa path, tidak diubah
    }

    // Non-SuperAdmin hanya boleh mengakses perusahaannya sendiri.
    private void assertTenantScope(Long perusahaanId) {
        if (JwtContext.hasRole("SuperAdmin")) {
            return;
        }
        Long currentPerusahaanId = tenantResolver.currentPerusahaanId();
        if (currentPerusahaanId == null || !currentPerusahaanId.equals(perusahaanId)) {
            throw new BusinessException("Tidak berhak mengakses perusahaan lain");
        }
    }

    public PaginationResponse<PerusahaanResponse> getAllPerusahaan(int page, int size, String search,
            Long currentUserId) {
        if (currentUserId == null) {
            log.info("User ID not found in JWT token");
            throw new BusinessException("User ID not found in JWT token");
        }

        int zeroBasedPage = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(zeroBasedPage, PaginationUtil.clampLimit(size), Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Perusahaan> perusahaanPage;

        if (search != null && !search.trim().isEmpty()) {
            perusahaanPage = perusahaanRepository.searchAll(search.trim(), pageable);
        } else {
            perusahaanPage = perusahaanRepository.findAll(pageable);
        }

        List<PerusahaanResponse> perusahaanResponses = perusahaanPage.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        PaginationResponse.PaginationInfo paginationInfo = new PaginationResponse.PaginationInfo();
        paginationInfo.setCurrent_page((long) page);
        paginationInfo.setPer_page(size);
        paginationInfo.setTotal(perusahaanPage.getTotalElements());
        paginationInfo.setTotal_pages((long) perusahaanPage.getTotalPages());
        paginationInfo.setHas_more(perusahaanPage.hasNext() ? 1L : 0L);

        return PaginationResponse.<PerusahaanResponse>builder()
                .data(perusahaanResponses)
                .currentPage(page)
                .totalPages(perusahaanPage.getTotalPages())
                .total(perusahaanPage.getTotalElements())
                .totalItems(perusahaanPage.getTotalElements())
                .perPage(size)
                .hasNext(perusahaanPage.hasNext())
                .hasPrevious(perusahaanPage.hasPrevious())
                .pagination(paginationInfo)
                .build();
    }

    private PerusahaanResponse convertToResponse(Perusahaan perusahaan) {
        return PerusahaanResponse.builder()
                .id(perusahaan.getId())
                .namaPerusahaan(perusahaan.getNamaPerusahaan())
                .alamat(perusahaan.getAlamat())
                .telepon(perusahaan.getTelepon())
                .logo(perusahaan.getLogo())
                .emailOwner(perusahaan.getEmailOwner())
                .kodeLangganan(perusahaan.getKodeLangganan())
                .statusPlatform(perusahaan.getStatusPlatform())
                .platformExpiredAt(perusahaan.getPlatformExpiredAt())
                .platformGraceUntil(perusahaan.getPlatformGraceUntil())
                .trialEndedAt(perusahaan.getTrialEndedAt())
                .platformLimitedUntil(perusahaan.getPlatformLimitedUntil())
                .platformSuspendedUntil(perusahaan.getPlatformSuspendedUntil())
                .terminatedAt(perusahaan.getTerminatedAt())
                .createdAt(perusahaan.getCreatedAt())
                .build();
    }

    public PerusahaanResponse getPerusahaanByIdAsync(Long id, Long currentUserId) {
        if (currentUserId == null) {
            log.info("User ID not found");
            throw new BusinessException("User ID not found");
        }
        assertTenantScope(id);

        return perusahaanRepository.findById(id)
                .map(this::convertToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Perusahaan dengan ID " + id + " tidak ditemukan"));
    }

    public PerusahaanResponse createPerusahaanAsync(CreatePerusahaanRequest request, Long currentUserId) {
        if (currentUserId == null) {
            log.info("User ID not found");
            throw new BusinessException("User ID not found");
        }

        if (perusahaanRepository.existsByNamaPerusahaanIgnoreCase(request.getNamaPerusahaan())) {
            throw new BusinessException("Nama perusahaan sudah terdaftar: " + request.getNamaPerusahaan());
        }

        LocalDateTime now = LocalDateTime.now();
        int billingDay = Math.min(now.getDayOfMonth(), 28);
        Perusahaan perusahaan = Perusahaan.builder()
                .namaPerusahaan(request.getNamaPerusahaan())
                .alamat(request.getAlamat())
                .telepon(request.getTelepon())
                .emailOwner(request.getEmailOwner())
                .statusPlatform(PlatformStatus.ACTIVE)
                .billingDay(billingDay)
                .createdAt(now)
                .build();

        Perusahaan savedPerusahaan = perusahaanRepository.save(perusahaan);

        // Logo butuh id/createdAt/kodeLangganan -> proses setelah tersimpan.
        if (request.getLogo() != null && request.getLogo().startsWith("data:")) {
            applyLogo(savedPerusahaan, request.getLogo());
            savedPerusahaan = perusahaanRepository.save(savedPerusahaan);
        }

        // Optional: jika user pembuat belum punya membership manapun, buat membership Owner
        // ke perusahaan baru ini (multi-aktif: membership ke perusahaan lain dibiarkan).
        User user = userRepository.findById(currentUserId).orElse(null);
        if (user != null && userPerusahaanRepository.findByUserId(user.getId()).isEmpty()) {
            Role ownerRole = roleRepository.findByName("Owner").orElse(null);
            UserPerusahaan membership = UserPerusahaan.builder()
                    .user(user)
                    .perusahaan(savedPerusahaan)
                    .role(ownerRole)
                    .status("1")
                    .build();
            userPerusahaanRepository.save(membership);
        }

        return convertToResponse(savedPerusahaan);
    }

    public PerusahaanResponse updatePerusahaanAsync(Long id, CreatePerusahaanRequest request, Long currentUserId) {
        if (currentUserId == null) {
            log.info("User ID not found");
            throw new BusinessException("User ID not found");
        }
        assertTenantScope(id);

        Perusahaan existingPerusahaan = perusahaanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perusahaan tidak ditemukan"));

        if (!existingPerusahaan.getNamaPerusahaan().equalsIgnoreCase(request.getNamaPerusahaan()) &&
                perusahaanRepository.existsByNamaPerusahaanIgnoreCaseAndIdNot(request.getNamaPerusahaan(), id)) {
            throw new BusinessException("Nama perusahaan sudah terdaftar: " + request.getNamaPerusahaan());
        }

        existingPerusahaan.setNamaPerusahaan(request.getNamaPerusahaan());
        existingPerusahaan.setAlamat(request.getAlamat());
        existingPerusahaan.setTelepon(request.getTelepon());
        existingPerusahaan.setEmailOwner(request.getEmailOwner());
        applyLogo(existingPerusahaan, request.getLogo());

        Perusahaan updatedPerusahaan = perusahaanRepository.save(existingPerusahaan);
        return convertToResponse(updatedPerusahaan);
    }

    /**
     * Assign kode langganan jika belum ada; return kode (existing atau baru).
     * Logika urutan sama dengan {@code TagihanInvoiceProcessor}.
     */
    public String ensureKodeLangganan(Perusahaan perusahaan) {
        String kode = perusahaan.getKodeLangganan();
        if (kode != null && !kode.trim().isEmpty()) {
            return kode.trim();
        }
        Integer maxCounter = perusahaanRepository.findMaxKodeLanggananCounter();
        kode = String.format("%04d", maxCounter + 1);
        perusahaan.setKodeLangganan(kode);
        return kode;
    }

    public PerusahaanResponse generateKodeLanggananAsync(Long id, Long currentUserId) {
        if (currentUserId == null) {
            throw new BusinessException("User ID not found");
        }
        assertTenantScope(id);

        Perusahaan perusahaan = perusahaanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perusahaan tidak ditemukan"));

        if (perusahaan.getKodeLangganan() != null && !perusahaan.getKodeLangganan().trim().isEmpty()) {
            throw new BusinessException("Kode perusahaan sudah ada");
        }

        ensureKodeLangganan(perusahaan);
        Perusahaan saved = perusahaanRepository.save(perusahaan);
        log.info("Kode langganan {} dibuat untuk perusahaan ID: {}", saved.getKodeLangganan(), id);
        return convertToResponse(saved);
    }

    public Boolean deactivatePerusahaan(Long id) {
        Perusahaan perusahaan = perusahaanRepository.findById(id).orElse(null);
        if (perusahaan == null) {
            return false;
        }
        perusahaan.setStatusPlatform(PlatformStatus.SUSPENDED);
        perusahaanRepository.save(perusahaan);
        log.info("Perusahaan dinonaktifkan (SUSPENDED): id={}", id);
        return true;
    }

    /**
     * Aktifkan kembali perusahaan yang sudah melewati masa toleransi (GRACE_PERIOD,
     * EXPIRED_LIMITED, SUSPENDED, termasuk TERMINATED) sehingga tenant bisa beroperasi lagi.
     *
     * Seluruh boundary cascade dikosongkan lewat {@link PlatformLifecycleService#activate},
     * dan billing day di-anchor ulang ke hari ini agar tagihan berikutnya mengikuti siklus baru.
     *
     * @param lunasiTagihan bila true, semua tagihan tertunggak ikut ditandai lunas
     * @return jumlah tagihan yang dilunasi, atau null bila perusahaan tidak ditemukan
     */
    @Transactional
    public Integer activatePerusahaan(Long id, boolean lunasiTagihan) {
        Perusahaan perusahaan = perusahaanRepository.findById(id).orElse(null);
        if (perusahaan == null) {
            return null;
        }

        int tagihanDilunasi = lunasiTagihan ? tagihanPlatformService.markAllUnpaidAsPaid(id) : 0;

        String statusSebelum = perusahaan.getStatusPlatform();
        platformLifecycleService.activate(perusahaan);
        perusahaan.setBillingDay(platformLifecycleService.resolveBillingDay(LocalDateTime.now()));
        perusahaanRepository.save(perusahaan);

        log.info("Perusahaan diaktifkan kembali: id={}, status {} -> ACTIVE, {} tagihan dilunasi",
                id, statusSebelum, tagihanDilunasi);
        return tagihanDilunasi;
    }
}
