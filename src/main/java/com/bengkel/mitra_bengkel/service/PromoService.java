package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.constant.PromoBenefitType;
import com.bengkel.mitra_bengkel.constant.PromoRuleType;
import com.bengkel.mitra_bengkel.constant.PromoTargetType;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.promo.*;
import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.PelangganRepository;
import com.bengkel.mitra_bengkel.repository.PenjualanRepository;
import com.bengkel.mitra_bengkel.repository.PromoRepository;
import com.bengkel.mitra_bengkel.repository.PromoUsageRepository;
import com.bengkel.mitra_bengkel.repository.TransaksiRepository;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Promo engine generik (MVP): target SERVICE/PRODUCT/ALL_TRANSACTION,
 * rule MIN_AMOUNT/MIN_QTY, benefit PERCENTAGE_DISCOUNT/FIXED_DISCOUNT.
 * Di-scope per perusahaan; cabang null pada promo = berlaku semua cabang.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PromoService {

    private static final Logger log = LoggerFactory.getLogger(PromoService.class);

    private final PromoRepository promoRepository;
    private final PromoUsageRepository promoUsageRepository;
    private final TransaksiRepository transaksiRepository;
    private final PenjualanRepository penjualanRepository;
    private final PelangganRepository pelangganRepository;
    private final NotificationService notificationService;

    // ─── CRUD ────────────────────────────────────────────────────────────────

    public PaginationResponse<PromoResponse> getAllWithPagination(int page, int perPage, String search,
            String status, Long perusahaanId) {
        if (status != null && status.trim().isEmpty()) {
            status = null;
        }
        // Jangan kirim NULL untuk search: Postgres tidak bisa infer tipe parameter
        // di dalam LOWER(CONCAT('%', :search, '%')) dan menganggapnya bytea
        // ("function lower(bytea) does not exist"). Pakai string kosong = match semua.
        search = (search == null) ? "" : search.trim();
        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("id").descending());
        Page<Promo> promoPage = promoRepository.searchByTenant(search, perusahaanId, status, pageable);

        List<PromoResponse> data = promoPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<PromoResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(promoPage.getTotalElements())
                .totalPages(promoPage.getTotalPages())
                .hasNext(promoPage.hasNext())
                .hasPrevious(promoPage.hasPrevious())
                .build();
    }

    public PromoResponse getById(Long id, Long perusahaanId) {
        Promo promo = promoRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Promo tidak ditemukan"));
        return mapToResponse(promo);
    }

    public PromoResponse create(CreatePromoRequest request, Long perusahaanId, Long userId) {
        validateRequest(request);

        Promo promo = new Promo();
        promo.setPerusahaan(refPerusahaan(perusahaanId));
        promo.setCabang(refCabang(request.getCabangId()));
        promo.setKode(normalizeKode(request.getKode()));
        promo.setNama(request.getNama());
        promo.setDeskripsi(request.getDeskripsi());
        promo.setPromoKind(request.getPromoKind());
        promo.setTanggalMulai(request.getTanggalMulai());
        promo.setTanggalSelesai(request.getTanggalSelesai());
        promo.setKuota(request.getKuota());
        promo.setKuotaTerpakai(0);
        promo.setStatus(request.getStatus() != null ? request.getStatus() : "1");
        promo.setCreatedBy(userId);

        applyChildren(promo, request);

        Promo saved = promoRepository.save(promo);
        log.info("Promo dibuat id={} nama={}", saved.getId(), saved.getNama());
        return mapToResponse(saved);
    }

    public PromoResponse update(Long id, UpdatePromoRequest request, Long perusahaanId, Long userId) {
        validateRequest(request);

        Promo promo = promoRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Promo tidak ditemukan"));

        promo.setCabang(refCabang(request.getCabangId()));
        promo.setKode(normalizeKode(request.getKode()));
        promo.setNama(request.getNama());
        promo.setDeskripsi(request.getDeskripsi());
        promo.setPromoKind(request.getPromoKind());
        promo.setTanggalMulai(request.getTanggalMulai());
        promo.setTanggalSelesai(request.getTanggalSelesai());
        promo.setKuota(request.getKuota());
        if (request.getStatus() != null) {
            promo.setStatus(request.getStatus());
        }
        promo.setUpdatedBy(userId);

        // Replace penuh target/rule/benefit
        promo.getTargets().clear();
        promo.getRules().clear();
        promo.getBenefits().clear();
        applyChildren(promo, request);

        Promo saved = promoRepository.save(promo);
        return mapToResponse(saved);
    }

    public Boolean delete(Long id, Long perusahaanId) {
        Promo promo = promoRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Promo tidak ditemukan"));

        if (promo.getKuotaTerpakai() != null && promo.getKuotaTerpakai() > 0) {
            // Sudah pernah dipakai → soft delete agar histori promo_usage tetap konsisten
            promo.setStatus("0");
            promoRepository.save(promo);
            log.info("Promo id={} di-soft-delete karena sudah pernah digunakan", id);
        } else {
            promoRepository.delete(promo);
            log.info("Promo id={} di-hard-delete", id);
        }
        return true;
    }

    // ─── PUBLISH (kirim notifikasi FCM) ──────────────────────────────────────────

    /**
     * Publikasikan promo ke pelanggan: simpan histori notifikasi + kirim push FCM.
     * Penerima: bila promo punya cabang → pelanggan yang pernah bertransaksi di cabang itu;
     * bila tidak → seluruh pelanggan aktif tenant. Judul/pesan kosong mengambil default
     * dari nama/deskripsi promo.
     *
     * @return jumlah pelanggan yang dinotifikasi.
     */
    public int publish(Long id, Long perusahaanId, String title, String message, Long userId) {
        Promo promo = promoRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Promo tidak ditemukan"));

        // Jangan kirim notifikasi untuk promo yang tidak bisa dipakai lagi. Syaratnya
        // kebalikan dari PromoRepository.findAktif, kecuali promo yang belum mulai —
        // mengumumkan promo yang akan datang tetap diperbolehkan.
        if (promo.getTanggalSelesai() != null
                && promo.getTanggalSelesai().toLocalDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Promo sudah berakhir, tidak dapat dipublikasikan");
        }
        if (promo.getKuota() != null
                && (promo.getKuotaTerpakai() == null ? 0 : promo.getKuotaTerpakai()) >= promo.getKuota()) {
            throw new BusinessException("Kuota promo sudah habis, tidak dapat dipublikasikan");
        }
        if (!"1".equals(promo.getStatus())) {
            throw new BusinessException("Promo non-aktif, tidak dapat dipublikasikan");
        }

        String finalTitle = (title != null && !title.isBlank()) ? title.trim() : promo.getNama();
        String finalMessage = (message != null && !message.isBlank())
                ? message.trim()
                : (promo.getDeskripsi() != null ? promo.getDeskripsi() : promo.getNama());

        List<Pelanggan> penerima = (promo.getCabang() != null)
                ? pelangganRepository.findActiveByCabangId(promo.getCabang().getId())
                : pelangganRepository.findByPerusahaanId(perusahaanId);

        for (Pelanggan p : penerima) {
            notificationService.notifyPromo(p, promo.getId(), finalTitle, finalMessage);
        }

        log.info("Promo id={} dipublikasikan oleh user={}: cabangId={}, penerima={}",
                promo.getId(), userId,
                promo.getCabang() != null ? promo.getCabang().getId() : null, penerima.size());
        return penerima.size();
    }

    // ─── EVALUASI ──────────────────────────────────────────────────────────────

    /**
     * Mengembalikan daftar promo valid + estimasi diskon untuk keranjang.
     * Mengikuti Flow Validasi Promo: periode → kuota → target → rule → benefit.
     */
    @Transactional(readOnly = true)
    public List<PromoValidResponse> evaluasi(EvaluasiPromoRequest request, Long perusahaanId, Long cabangId) {
        List<Promo> aktif = promoRepository.findAktif(perusahaanId, cabangId, LocalDateTime.now());

        List<PromoValidResponse> hasil = new ArrayList<>();
        for (Promo promo : aktif) {
            // Bila request berisi kode voucher spesifik, batasi ke promo dgn kode itu
            if (request.getKode() != null && !request.getKode().isBlank()
                    && !request.getKode().equalsIgnoreCase(promo.getKode())) {
                continue;
            }
            PromoValidResponse valid = evaluasiSatu(promo, request.getItems());
            if (valid != null) {
                hasil.add(valid);
            }
        }
        return hasil;
    }

    private PromoValidResponse evaluasiSatu(Promo promo, List<EvaluasiPromoRequest.Item> items) {
        BigDecimal qualifyingAmount = qualifyingAmount(promo, items);
        if (qualifyingAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return null; // tidak ada item yang cocok target
        }
        int qualifyingQty = qualifyingQty(promo, items);
        BigDecimal totalAmount = totalAmount(items);

        // Rule
        for (PromoRule rule : promo.getRules()) {
            if (!cekRule(rule, totalAmount, qualifyingQty)) {
                return null;
            }
        }

        // Benefit (ambil benefit pertama yang dapat dihitung)
        BigDecimal discount = BigDecimal.ZERO;
        String benefitType = null;
        BigDecimal benefitValue = null;
        for (PromoBenefit benefit : promo.getBenefits()) {
            BigDecimal d = hitungBenefit(benefit, qualifyingAmount);
            if (d != null) {
                discount = d;
                benefitType = benefit.getBenefitType();
                benefitValue = benefit.getBenefitValue();
                break;
            }
        }
        if (benefitType == null || discount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        return PromoValidResponse.builder()
                .promoId(promo.getId())
                .kode(promo.getKode())
                .nama(promo.getNama())
                .benefitType(benefitType)
                .benefitValue(benefitValue)
                .discountAmount(discount)
                .build();
    }

    /** Nominal item yang memenuhi target promo. ALL_TRANSACTION = seluruh keranjang. */
    private BigDecimal qualifyingAmount(Promo promo, List<EvaluasiPromoRequest.Item> items) {
        boolean all = promo.getTargets().isEmpty()
                || promo.getTargets().stream()
                        .anyMatch(t -> PromoTargetType.ALL_TRANSACTION.equals(t.getTargetType()));
        if (all) {
            return totalAmount(items);
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (EvaluasiPromoRequest.Item item : items) {
            if (matchTarget(promo, item)) {
                sum = sum.add(lineSubtotal(item));
            }
        }
        return sum;
    }

    private int qualifyingQty(Promo promo, List<EvaluasiPromoRequest.Item> items) {
        boolean all = promo.getTargets().isEmpty()
                || promo.getTargets().stream()
                        .anyMatch(t -> PromoTargetType.ALL_TRANSACTION.equals(t.getTargetType()));
        int qty = 0;
        for (EvaluasiPromoRequest.Item item : items) {
            if (all || matchTarget(promo, item)) {
                qty += item.getQty() != null ? item.getQty() : 0;
            }
        }
        return qty;
    }

    private boolean matchTarget(Promo promo, EvaluasiPromoRequest.Item item) {
        for (PromoTarget t : promo.getTargets()) {
            if (!t.getTargetType().equals(item.getTargetType())) {
                continue;
            }
            // targetId null = berlaku untuk seluruh jenis tsb; jika diisi harus cocok refId
            if (t.getTargetId() == null || t.getTargetId().equals(item.getRefId())) {
                return true;
            }
        }
        return false;
    }

    private boolean cekRule(PromoRule rule, BigDecimal totalAmount, int qty) {
        String type = rule.getRuleType();
        if (PromoRuleType.MIN_AMOUNT.equals(type)) {
            BigDecimal min = parseDecimal(rule.getRuleValue());
            return min == null || totalAmount.compareTo(min) >= 0;
        }
        if (PromoRuleType.MIN_QTY.equals(type)) {
            Integer min = parseInt(rule.getRuleValue());
            return min == null || qty >= min;
        }
        // Rule type di luar MVP dianggap belum didukung → promo dilewati agar tidak salah apply
        log.debug("Rule type {} belum didukung, promo dilewati", type);
        return false;
    }

    private BigDecimal hitungBenefit(PromoBenefit benefit, BigDecimal qualifyingAmount) {
        String type = benefit.getBenefitType();
        BigDecimal value = benefit.getBenefitValue() != null ? benefit.getBenefitValue() : BigDecimal.ZERO;
        if (PromoBenefitType.PERCENTAGE_DISCOUNT.equals(type)) {
            return qualifyingAmount.multiply(value)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        if (PromoBenefitType.FIXED_DISCOUNT.equals(type)) {
            // Diskon nominal tidak boleh melebihi nominal yang memenuhi syarat
            return value.min(qualifyingAmount);
        }
        return null; // benefit di luar MVP
    }

    // ─── APPLY ──────────────────────────────────────────────────────────────────

    /** Terapkan promo pada transaksi servis: tulis diskon, recompute total, catat usage, +kuota. */
    public BigDecimal applyToTransaksi(Long transaksiId, Long promoId, Long perusahaanId, Long userId) {
        Transaksi transaksi = transaksiRepository.findById(transaksiId)
                .filter(t -> t.getPerusahaan() != null && perusahaanId.equals(t.getPerusahaan().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            throw new BusinessException("Transaksi yang sudah lunas, promo tidak dapat diubah/dihapus");
        }

        Promo promo = lockPromoUntukApply(promoId, perusahaanId);
        if (promoUsageRepository.existsByPromoIdAndTransaksiId(promoId, transaksiId)) {
            throw new BusinessException("Promo sudah diterapkan pada transaksi ini");
        }

        Long pelangganId = transaksi.getPelanggan() != null ? toLong(transaksi.getPelanggan().getId()) : null;
        EvaluasiPromoRequest req = EvaluasiPromoRequest.builder()
                .pelangganId(pelangganId)
                .items(itemsDariTransaksi(transaksi))
                .build();
        PromoValidResponse valid = evaluasiSatu(promo, req.getItems());
        if (valid == null) {
            throw new BusinessException("Promo tidak memenuhi syarat untuk transaksi ini");
        }
        BigDecimal diskon = valid.getDiscountAmount();

        // Tulis nominal promo (diskon manual dibiarkan, ditumpuk) + recompute total
        transaksi.setNominalPromo(diskon);
        transaksi.setPromoId(promo.getId());
        transaksi.setPromoKode(promo.getKode());
        transaksi.setPromoNama(promo.getNama());
        recomputeTransaksiTotal(transaksi);

        transaksi.setUpdatedBy(userId);
        transaksiRepository.save(transaksi);

        catatUsage(promo, perusahaanId, pelangganId, transaksiId, null, diskon);
        return diskon;
    }

    /** Terapkan promo pada penjualan barang: tulis diskon, recompute total, catat usage, +kuota. */
    public BigDecimal applyToPenjualan(Long penjualanId, Long promoId, Long perusahaanId, Long userId) {
        Penjualan penjualan = penjualanRepository.findById(penjualanId)
                .filter(p -> p.getPerusahaan() != null && perusahaanId.equals(p.getPerusahaan().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Penjualan tidak ditemukan"));

        if ("lunas".equalsIgnoreCase(penjualan.getStatusPembayaran())) {
            throw new BusinessException("Penjualan yang sudah lunas, promo tidak dapat diubah/dihapus");
        }

        Promo promo = lockPromoUntukApply(promoId, perusahaanId);
        if (promoUsageRepository.existsByPromoIdAndPenjualanId(promoId, penjualanId)) {
            throw new BusinessException("Promo sudah diterapkan pada penjualan ini");
        }

        PromoValidResponse valid = evaluasiSatu(promo, itemsDariPenjualan(penjualan));
        if (valid == null) {
            throw new BusinessException("Promo tidak memenuhi syarat untuk penjualan ini");
        }
        BigDecimal diskon = valid.getDiscountAmount();

        penjualan.setNominalPromo(diskon);
        penjualan.setPromoId(promo.getId());
        penjualan.setPromoKode(promo.getKode());
        penjualan.setPromoNama(promo.getNama());
        recomputePenjualanTotal(penjualan);

        penjualan.setUpdatedBy(userId);
        penjualanRepository.save(penjualan);

        Long pelangganId = penjualan.getPelanggan() != null ? toLong(penjualan.getPelanggan().getId()) : null;
        catatUsage(promo, perusahaanId, pelangganId, null, penjualanId, diskon);
        return diskon;
    }

    /** Resolusi kode → promo lalu terapkan ke transaksi. Mengembalikan info promo + diskon. */
    public PromoValidResponse applyToTransaksiByKode(Long transaksiId, String kode, Long perusahaanId, Long userId) {
        Promo promo = promoRepository.findByPerusahaanIdAndKode(perusahaanId, normalizeKode(kode))
                .orElseThrow(() -> new BusinessException("Kode promo tidak ditemukan"));
        BigDecimal diskon = applyToTransaksi(transaksiId, promo.getId(), perusahaanId, userId);
        return PromoValidResponse.builder()
                .promoId(promo.getId())
                .kode(promo.getKode())
                .nama(promo.getNama())
                .discountAmount(diskon)
                .build();
    }

    /** Resolusi kode → promo lalu terapkan ke penjualan. Mengembalikan info promo + diskon. */
    public PromoValidResponse applyToPenjualanByKode(Long penjualanId, String kode, Long perusahaanId, Long userId) {
        Promo promo = promoRepository.findByPerusahaanIdAndKode(perusahaanId, normalizeKode(kode))
                .orElseThrow(() -> new BusinessException("Kode promo tidak ditemukan"));
        BigDecimal diskon = applyToPenjualan(penjualanId, promo.getId(), perusahaanId, userId);
        return PromoValidResponse.builder()
                .promoId(promo.getId())
                .kode(promo.getKode())
                .nama(promo.getNama())
                .discountAmount(diskon)
                .build();
    }

    /**
     * Lepas promo dari transaksi servis: hapus usage, kembalikan kuota, bersihkan
     * nominal/identitas promo di transaksi, lalu recompute total. Idempoten bila
     * transaksi tidak memiliki promo.
     */
    public void removeFromTransaksi(Long transaksiId, Long perusahaanId, Long userId) {
        Transaksi transaksi = transaksiRepository.findById(transaksiId)
                .filter(t -> t.getPerusahaan() != null && perusahaanId.equals(t.getPerusahaan().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if ("lunas".equalsIgnoreCase(transaksi.getStatusPembayaran())) {
            throw new BusinessException("Transaksi yang sudah lunas, promo tidak dapat diubah/dihapus");
        }

        // Hapus seluruh usage milik transaksi ini & kembalikan kuota tiap promo.
        List<PromoUsage> usages = promoUsageRepository.findByTransaksiId(transaksiId);
        for (PromoUsage usage : usages) {
            promoRepository.findByIdAndPerusahaanId(usage.getPromoId(), perusahaanId).ifPresent(promo -> {
                int terpakai = promo.getKuotaTerpakai() != null ? promo.getKuotaTerpakai() : 0;
                promo.setKuotaTerpakai(Math.max(0, terpakai - 1));
                promoRepository.save(promo);
            });
            promoUsageRepository.delete(usage);
        }

        transaksi.setNominalPromo(BigDecimal.ZERO);
        transaksi.setPromoId(null);
        transaksi.setPromoKode(null);
        transaksi.setPromoNama(null);
        recomputeTransaksiTotal(transaksi);
        transaksi.setUpdatedBy(userId);
        transaksiRepository.save(transaksi);
    }

    /**
     * Lepas promo dari penjualan: hapus usage, kembalikan kuota, bersihkan
     * nominal/identitas promo di penjualan, lalu recompute total. Idempoten bila
     * penjualan tidak memiliki promo.
     */
    public void removeFromPenjualan(Long penjualanId, Long perusahaanId, Long userId) {
        Penjualan penjualan = penjualanRepository.findById(penjualanId)
                .filter(p -> p.getPerusahaan() != null && perusahaanId.equals(p.getPerusahaan().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Penjualan tidak ditemukan"));

        if ("lunas".equalsIgnoreCase(penjualan.getStatusPembayaran())) {
            throw new BusinessException("Penjualan yang sudah lunas, promo tidak dapat diubah/dihapus");
        }

        // Hapus seluruh usage milik penjualan ini & kembalikan kuota tiap promo.
        List<PromoUsage> usages = promoUsageRepository.findByPenjualanId(penjualanId);
        for (PromoUsage usage : usages) {
            promoRepository.findByIdAndPerusahaanId(usage.getPromoId(), perusahaanId).ifPresent(promo -> {
                int terpakai = promo.getKuotaTerpakai() != null ? promo.getKuotaTerpakai() : 0;
                promo.setKuotaTerpakai(Math.max(0, terpakai - 1));
                promoRepository.save(promo);
            });
            promoUsageRepository.delete(usage);
        }

        penjualan.setNominalPromo(BigDecimal.ZERO);
        penjualan.setPromoId(null);
        penjualan.setPromoKode(null);
        penjualan.setPromoNama(null);
        recomputePenjualanTotal(penjualan);
        penjualan.setUpdatedBy(userId);
        penjualanRepository.save(penjualan);
    }

    private Promo lockPromoUntukApply(Long promoId, Long perusahaanId) {
        Promo promo = promoRepository.findByIdAndPerusahaanId(promoId, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Promo tidak ditemukan"));
        if (!"1".equals(promo.getStatus())) {
            throw new BusinessException("Promo tidak aktif");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(promo.getTanggalMulai()) || now.isAfter(promo.getTanggalSelesai())) {
            throw new BusinessException("Promo di luar periode berlaku");
        }
        if (promo.getKuota() != null && promo.getKuotaTerpakai() >= promo.getKuota()) {
            throw new BusinessException("Kuota promo sudah habis");
        }
        return promo;
    }

    private void catatUsage(Promo promo, Long perusahaanId, Long pelangganId,
            Long transaksiId, Long penjualanId, BigDecimal diskon) {
        promoUsageRepository.save(PromoUsage.builder()
                .perusahaanId(perusahaanId)
                .promoId(promo.getId())
                .pelangganId(pelangganId)
                .transaksiId(transaksiId)
                .penjualanId(penjualanId)
                .discountAmount(diskon)
                .usedAt(LocalDateTime.now())
                .build());

        promo.setKuotaTerpakai((promo.getKuotaTerpakai() != null ? promo.getKuotaTerpakai() : 0) + 1);
        promoRepository.save(promo);
    }

    // ─── Helpers total ───────────────────────────────────────────────────────────

    private void recomputeTransaksiTotal(Transaksi t) {
        BigDecimal subtotal = nz(t.getSubtotalLayanan()).add(nz(t.getSubtotalBarang()));
        BigDecimal base = subtotal.subtract(nz(t.getDiskon())).subtract(nz(t.getNominalPromo()));
        BigDecimal pajakPersen = nz(t.getPajakPersen());
        BigDecimal nilaiPajak = base.multiply(pajakPersen).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        t.setNilaiPajak(nilaiPajak);
        BigDecimal totalBiaya = base.add(nilaiPajak).add(nz(t.getFeePlatform()));
        t.setTotalBiaya(totalBiaya);
        BigDecimal finalTotal = totalBiaya.divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(100));
        t.setPembulatan(finalTotal.subtract(totalBiaya));
        t.setFinalTotalBiaya(finalTotal);
    }

    private void recomputePenjualanTotal(Penjualan p) {
        BigDecimal subtotal = nz(p.getSubtotalPenjualan());
        BigDecimal base = subtotal.subtract(nz(p.getDiskon())).subtract(nz(p.getNominalPromo()));
        BigDecimal pajakPersen = nz(p.getPajakPersen());
        BigDecimal nilaiPajak = base.multiply(pajakPersen).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        p.setNilaiPajak(nilaiPajak);
        BigDecimal totalBiaya = base.add(nilaiPajak).add(nz(p.getFeePlatform()));
        p.setTotalPenjualan(totalBiaya);
        BigDecimal finalTotal = totalBiaya.divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(100));
        p.setPembulatan(finalTotal.subtract(totalBiaya));
        p.setFinalTotal(finalTotal);
    }

    private List<EvaluasiPromoRequest.Item> itemsDariTransaksi(Transaksi t) {
        List<EvaluasiPromoRequest.Item> items = new ArrayList<>();
        for (TransaksiLayanan tl : t.getTransaksiLayananList()) {
            items.add(EvaluasiPromoRequest.Item.builder()
                    .targetType(PromoTargetType.SERVICE)
                    .refId(tl.getLayanan() != null ? tl.getLayanan().getId() : null)
                    .qty(1)
                    .harga(nz(tl.getHargaLayananSnapshot()))
                    .build());
        }
        for (TransaksiBarang tb : t.getTransaksiBarangList()) {
            items.add(EvaluasiPromoRequest.Item.builder()
                    .targetType(PromoTargetType.PRODUCT)
                    .refId(tb.getBarang() != null ? tb.getBarang().getId() : null)
                    .qty(tb.getJumlah() != null ? tb.getJumlah() : 0)
                    .harga(nz(tb.getHargaBarangSnapshot()))
                    .build());
        }
        return items;
    }

    private List<EvaluasiPromoRequest.Item> itemsDariPenjualan(Penjualan p) {
        List<EvaluasiPromoRequest.Item> items = new ArrayList<>();
        if (p.getPenjualanDetails() == null) {
            return items;
        }
        for (PenjualanDetail d : p.getPenjualanDetails()) {
            items.add(EvaluasiPromoRequest.Item.builder()
                    .targetType(PromoTargetType.PRODUCT)
                    .refId(d.getBarang() != null ? d.getBarang().getId() : null)
                    .qty(d.getJumlah() != null ? d.getJumlah() : 0)
                    .harga(nz(d.getHargaBarangSnapshot()))
                    .build());
        }
        return items;
    }

    // ─── Util ──────────────────────────────────────────────────────────────────

    private BigDecimal totalAmount(List<EvaluasiPromoRequest.Item> items) {
        BigDecimal sum = BigDecimal.ZERO;
        for (EvaluasiPromoRequest.Item item : items) {
            sum = sum.add(lineSubtotal(item));
        }
        return sum;
    }

    private BigDecimal lineSubtotal(EvaluasiPromoRequest.Item item) {
        BigDecimal harga = nz(item.getHarga());
        int qty = item.getQty() != null ? item.getQty() : 0;
        return harga.multiply(BigDecimal.valueOf(qty));
    }

    private void validateRequest(CreatePromoRequest request) {
        if (request.getTanggalSelesai().isBefore(request.getTanggalMulai())) {
            throw new BusinessException("Tanggal selesai tidak boleh sebelum tanggal mulai");
        }
        if (request.getBenefits() == null || request.getBenefits().isEmpty()) {
            throw new BusinessException("Promo harus memiliki minimal satu benefit");
        }
    }

    private void applyChildren(Promo promo, CreatePromoRequest request) {
        if (request.getTargets() != null) {
            for (PromoTargetDto dto : request.getTargets()) {
                PromoTarget t = PromoTarget.builder()
                        .promo(promo)
                        .targetType(dto.getTargetType())
                        .targetId(dto.getTargetId())
                        .build();
                promo.getTargets().add(t);
            }
        }
        if (request.getRules() != null) {
            for (PromoRuleDto dto : request.getRules()) {
                PromoRule r = PromoRule.builder()
                        .promo(promo)
                        .ruleType(dto.getRuleType())
                        .operator(dto.getOperator())
                        .ruleValue(dto.getRuleValue())
                        .build();
                promo.getRules().add(r);
            }
        }
        if (request.getBenefits() != null) {
            for (PromoBenefitDto dto : request.getBenefits()) {
                PromoBenefit b = PromoBenefit.builder()
                        .promo(promo)
                        .benefitType(dto.getBenefitType())
                        .benefitValue(dto.getBenefitValue())
                        .targetType(dto.getTargetType())
                        .targetId(dto.getTargetId())
                        .build();
                promo.getBenefits().add(b);
            }
        }
    }

    private PromoResponse mapToResponse(Promo promo) {
        List<PromoTargetDto> targets = promo.getTargets().stream()
                .map(t -> PromoTargetDto.builder()
                        .id(t.getId()).targetType(t.getTargetType()).targetId(t.getTargetId()).build())
                .collect(Collectors.toList());
        List<PromoRuleDto> rules = promo.getRules().stream()
                .map(r -> PromoRuleDto.builder()
                        .id(r.getId()).ruleType(r.getRuleType()).operator(r.getOperator())
                        .ruleValue(r.getRuleValue()).build())
                .collect(Collectors.toList());
        List<PromoBenefitDto> benefits = promo.getBenefits().stream()
                .map(b -> PromoBenefitDto.builder()
                        .id(b.getId()).benefitType(b.getBenefitType()).benefitValue(b.getBenefitValue())
                        .targetType(b.getTargetType()).targetId(b.getTargetId()).build())
                .collect(Collectors.toList());

        return PromoResponse.builder()
                .id(promo.getId())
                .kode(promo.getKode())
                .nama(promo.getNama())
                .deskripsi(promo.getDeskripsi())
                .promoKind(promo.getPromoKind())
                .cabangId(promo.getCabang() != null ? promo.getCabang().getId() : null)
                .namaCabang(promo.getCabang() != null ? promo.getCabang().getNamaCabang() : null)
                .tanggalMulai(promo.getTanggalMulai())
                .tanggalSelesai(promo.getTanggalSelesai())
                .kuota(promo.getKuota())
                .kuotaTerpakai(promo.getKuotaTerpakai())
                .status(promo.getStatus())
                .createdAt(promo.getCreatedAt())
                .updatedAt(promo.getUpdatedAt())
                .targets(targets)
                .rules(rules)
                .benefits(benefits)
                .build();
    }

    private Perusahaan refPerusahaan(Long id) {
        Perusahaan p = new Perusahaan();
        p.setId(id);
        return p;
    }

    private Cabang refCabang(Long id) {
        if (id == null) {
            return null;
        }
        Cabang c = new Cabang();
        c.setId(id);
        return c;
    }

    private String normalizeKode(String kode) {
        return (kode == null || kode.isBlank()) ? null : kode.trim().toUpperCase();
    }

    private BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private Long toLong(Integer v) {
        return v != null ? v.longValue() : null;
    }

    private BigDecimal parseDecimal(String s) {
        try {
            return (s == null || s.isBlank()) ? null : new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInt(String s) {
        try {
            return (s == null || s.isBlank()) ? null : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
