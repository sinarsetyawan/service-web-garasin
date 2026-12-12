package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.constant.PromoTargetType;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.retur.CreateReturRequest;
import com.bengkel.mitra_bengkel.dto.retur.ReturResponse;
import com.bengkel.mitra_bengkel.dto.retur.UpdateReturRequest;
import com.bengkel.mitra_bengkel.entity.*;
import com.bengkel.mitra_bengkel.event.ReportRecomputeEvent;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.*;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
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
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ReturService {

        private static final Logger log = LoggerFactory.getLogger(ReturService.class);

        private final ReturRepository returRepository;
        private final ReturDetailRepository returDetailRepository;
        private final PenjualanDetailRepository penjualanDetailRepository;
        private final PembelianDetailRepository pembelianDetailRepository;
        private final PelangganRepository pelangganRepository;
        private final SupplierRepository supplierRepository;
        private final CabangRepository cabangRepository;
        private final NomorTransaksiService nomorTransaksiService;
        private final StokService stokService;
        private final MasterDataRepository masterDataRepository;
        private final ApplicationEventPublisher eventPublisher;
        private final PromoRepository promoRepository;
        private final PembayaranService pembayaranService;

        private void publishReportEvent(Long perusahaanId, Long cabangId, LocalDate... dates) {
                if (perusahaanId == null || dates == null) return;
                eventPublisher.publishEvent(ReportRecomputeEvent.of(perusahaanId, cabangId, dates));
        }

        // ───────────── READ ALL ─────────────

        public PaginationResponse<ReturResponse> getAllReturWithPagination(
                        int page, int perPage, String search, String status, String tipeRetur,
                        String startDate, String endDate, Long perusahaanId, Long cabangId) {

                log.info("Mengambil data retur - page:{}, perPage:{}, perusahaanId:{}, cabangId:{}",
                                page, perPage, perusahaanId, cabangId);

                String searchPattern = null;
                if (search != null && !search.trim().isEmpty()) {
                        searchPattern = "%" + search.toLowerCase() + "%";
                }
                String statusPattern = (status != null && !status.trim().isEmpty()) ? status.toLowerCase() : null;
                String tipeReturPattern = (tipeRetur != null && !tipeRetur.trim().isEmpty()) ? tipeRetur.toLowerCase()
                                : null;

                Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
                Page<Retur> returPage = returRepository.findAllWithPagination(
                                perusahaanId, cabangId, searchPattern, statusPattern, tipeReturPattern, pageable);

                List<ReturResponse> data = returPage.getContent().stream()
                                .map(this::mapToResponse)
                                .collect(Collectors.toList());

                return PaginationResponse.<ReturResponse>builder()
                                .data(data)
                                .currentPage(page)
                                .perPage(perPage)
                                .totalItems(returPage.getTotalElements())
                                .totalPages(returPage.getTotalPages())
                                .hasNext(returPage.hasNext())
                                .hasPrevious(returPage.hasPrevious())
                                .build();
        }

        // ───────────── READ BY ID ─────────────

        public ReturResponse getReturById(Long id, Long perusahaanId) {
                Retur retur = returRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFoundException("Retur tidak ditemukan"));
                if (!retur.getPerusahaan().getId().equals(perusahaanId)) {
                        throw new ResourceNotFoundException("Retur tidak ditemukan");
                }
                return mapToResponse(retur);
        }

        // ───────────── SAVE ─────────────

        public ReturResponse saveRetur(CreateReturRequest request, Long perusahaanId, Long cabangId) {
                log.info("Membuat retur baru tipe:{} referensiId:{}", request.getTipeRetur(), request.getReferensiId());

                Long userId = JwtContext.getCurrentUserId();

                Pelanggan pelanggan = null;
                Supplier supplier = null;

                if ("penjualan".equalsIgnoreCase(request.getTipeRetur())) {
                        pelanggan = pelangganRepository.findById(request.getPelangganId())
                                        .orElseThrow(() -> new ResourceNotFoundException("Pelanggan tidak ditemukan"));
                } else if ("pembelian".equalsIgnoreCase(request.getTipeRetur())) {
                        supplier = supplierRepository.findById(request.getSupplierId())
                                        .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));
                } else {
                        throw new BusinessException("Tipe retur tidak valid: " + request.getTipeRetur()
                                        + ". Harus 'penjualan' atau 'pembelian'");
                }

                Perusahaan perusahaan = new Perusahaan();
                perusahaan.setId(perusahaanId);

                Cabang cabang = new Cabang();
                cabang.setId(cabangId);

                // Generate nomor faktur retur
                Cabang cabangEntity = cabangRepository.findById(cabangId)
                                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
                String noFaktur = nomorTransaksiService.generateKode(perusahaanId, cabangId, "RT",
                                cabangEntity.getKodeCabang());

                // Build retur header
                Retur retur = new Retur();
                retur.setPelanggan(pelanggan);
                retur.setStatusRetur(request.getStatusRetur());
                retur.setSupplier(supplier);
                retur.setTipeRetur(request.getTipeRetur());
                retur.setReferensiId(request.getReferensiId());
                retur.setReferensiKode(request.getReferensiKode());
                retur.setAlasanRetur(request.getAlasanRetur());
                retur.setMetodePengembalian(request.getMetodePengembalian());
                retur.setPotonganRetur(BigDecimal.ZERO);
                retur.setPersenPotonganRetur(BigDecimal.ZERO);
                retur.setPersenPajakRetur(BigDecimal.ZERO);
                retur.setPajakRetur(BigDecimal.ZERO);
                retur.setNoFaktur(noFaktur);
                retur.setStatusRetur("draft");
                retur.setPerusahaan(perusahaan);
                retur.setCabang(cabang);
                retur.setCreatedBy(userId);

                int initialTotalJumlah = request.getDetails() != null ? request.getDetails().stream()
                                .mapToInt(CreateReturRequest.ReturDetailItem::getJumlah).sum() : 0;
                retur.setTotalJumlahRetur(initialTotalJumlah);
                retur.setTotalPengembalian(BigDecimal.ZERO);

                // Simpan dulu agar dapat ID untuk detail
                Retur savedRetur = returRepository.save(retur);

                // Process detail items
                List<ReturDetail> detailList = buildDetailList(savedRetur, request.getTipeRetur(),
                                request.getReferensiId(), request.getDetails(), null);

                int totalJumlah = detailList.stream().mapToInt(ReturDetail::getJumlah).sum();
                BigDecimal subtotalRetur = detailList.stream()
                                .map(d -> d.getSubtotalSnapshot() != null ? d.getSubtotalSnapshot() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                // ── Diskon / Potongan Retur ──
                BigDecimal persenPotonganRetur = BigDecimal.ZERO;
                BigDecimal potonganRetur = BigDecimal.ZERO;

                if (request.getPersenPotonganRetur() != null
                                && request.getPersenPotonganRetur().compareTo(BigDecimal.ZERO) > 0) {
                        persenPotonganRetur = request.getPersenPotonganRetur();
                        potonganRetur = subtotalRetur.multiply(persenPotonganRetur).divide(BigDecimal.valueOf(100), 2,
                                        RoundingMode.HALF_UP);
                } else if (request.getPotonganRetur() != null) {
                        potonganRetur = request.getPotonganRetur();
                }

                savedRetur.setPersenPotonganRetur(persenPotonganRetur);
                savedRetur.setPotonganRetur(potonganRetur);

                // ── Pajak dari MasterData ──
                BigDecimal pajakPersen = fetchMasterDataValue(perusahaanId, "pajak");
                BigDecimal baseAmount = subtotalRetur.subtract(potonganRetur);
                if (baseAmount.compareTo(BigDecimal.ZERO) < 0)
                        baseAmount = BigDecimal.ZERO;

                BigDecimal nilaiPajak = baseAmount.multiply(pajakPersen).divide(BigDecimal.valueOf(100), 2,
                                RoundingMode.HALF_UP);
                savedRetur.setPersenPajakRetur(pajakPersen);
                savedRetur.setPajakRetur(nilaiPajak);

                // ── Promo proporsional: porsi promo penjualan yang menempel pada item retur ──
                BigDecimal nominalPromoRetur = computePromoRetur(request.getTipeRetur(), detailList, perusahaanId,
                                savedRetur);

                BigDecimal totalPengembalian = baseAmount.add(nilaiPajak).subtract(nominalPromoRetur);
                if (totalPengembalian.compareTo(BigDecimal.ZERO) < 0)
                        totalPengembalian = BigDecimal.ZERO;

                savedRetur.setNominalPromoRetur(nominalPromoRetur);
                savedRetur.setTotalJumlahRetur(totalJumlah);
                savedRetur.setTotalPengembalian(totalPengembalian);
                returDetailRepository.saveAll(detailList);

                Retur result = returRepository.save(savedRetur);
                log.info("Retur berhasil dibuat: {}", result.getNoFaktur());
                publishReportEvent(perusahaanId, cabangId,
                                result.getTanggalRetur() != null ? result.getTanggalRetur().toLocalDate() : LocalDate.now());
                return mapToResponse(result);
        }

        // ───────────── UPDATE ─────────────

        public ReturResponse updateRetur(Long id, UpdateReturRequest request, Long perusahaanId, Long cabangId) {
                log.info("Mengupdate retur ID: {}", id);
                Long userId = JwtContext.getCurrentUserId();

                Retur retur = returRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFoundException("Retur tidak ditemukan"));

                if (!retur.getPerusahaan().getId().equals(perusahaanId)) {
                        throw new ResourceNotFoundException("Retur tidak ditemukan");
                }

                if ("lunas".equalsIgnoreCase(retur.getStatusRetur())) {
                        throw new BusinessException("Retur sudah lunas");
                }

                if (request.getAlasanRetur() != null)
                        retur.setAlasanRetur(request.getAlasanRetur());
                if (request.getMetodePengembalian() != null)
                        retur.setMetodePengembalian(request.getMetodePengembalian());

                // Deteksi transisi ke lunas SEBELUM status di-set
                boolean isTransitionToSelesai = request.getStatusRetur() != null
                                && "lunas".equalsIgnoreCase(request.getStatusRetur())
                                && !"lunas".equalsIgnoreCase(retur.getStatusRetur());

                if (request.getStatusRetur() != null)
                        retur.setStatusRetur(request.getStatusRetur());

                retur.setUpdatedAt(LocalDateTime.now());
                retur.setUpdatedBy(userId);

                // Replace detail list
                returDetailRepository.deleteAll(returDetailRepository.findAllByReturId(id));

                List<ReturDetail> detailList = buildDetailList(retur, retur.getTipeRetur(),
                                retur.getReferensiId(), mapUpdateToDetailItems(request.getDetails()), id);

                int totalJumlah = detailList.stream().mapToInt(ReturDetail::getJumlah).sum();
                BigDecimal subtotalRetur = detailList.stream()
                                .map(d -> d.getSubtotalSnapshot() != null ? d.getSubtotalSnapshot() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                // ── Diskon / Potongan Retur ──
                BigDecimal persenPotonganRetur = BigDecimal.ZERO;
                BigDecimal potonganRetur = BigDecimal.ZERO;

                if (request.getPersenPotonganRetur() != null
                                && request.getPersenPotonganRetur().compareTo(BigDecimal.ZERO) > 0) {
                        persenPotonganRetur = request.getPersenPotonganRetur();
                        potonganRetur = subtotalRetur.multiply(persenPotonganRetur).divide(BigDecimal.valueOf(100), 2,
                                        RoundingMode.HALF_UP);
                } else if (request.getPotonganRetur() != null) {
                        potonganRetur = request.getPotonganRetur();
                } else {
                        persenPotonganRetur = retur.getPersenPotonganRetur() != null ? retur.getPersenPotonganRetur()
                                        : BigDecimal.ZERO;
                        potonganRetur = retur.getPotonganRetur() != null ? retur.getPotonganRetur() : BigDecimal.ZERO;
                }

                retur.setPersenPotonganRetur(persenPotonganRetur);
                retur.setPotonganRetur(potonganRetur);

                // ── Pajak dari MasterData ──
                BigDecimal pajakPersen = fetchMasterDataValue(perusahaanId, "pajak");
                BigDecimal baseAmount = subtotalRetur.subtract(potonganRetur);
                if (baseAmount.compareTo(BigDecimal.ZERO) < 0)
                        baseAmount = BigDecimal.ZERO;

                BigDecimal nilaiPajak = baseAmount.multiply(pajakPersen).divide(BigDecimal.valueOf(100), 2,
                                RoundingMode.HALF_UP);
                retur.setPersenPajakRetur(pajakPersen);
                retur.setPajakRetur(nilaiPajak);

                // ── Promo proporsional: porsi promo penjualan yang menempel pada item retur ──
                BigDecimal nominalPromoRetur = computePromoRetur(retur.getTipeRetur(), detailList, perusahaanId, retur);

                BigDecimal totalPengembalian = baseAmount.add(nilaiPajak).subtract(nominalPromoRetur);
                if (totalPengembalian.compareTo(BigDecimal.ZERO) < 0)
                        totalPengembalian = BigDecimal.ZERO;

                retur.setNominalPromoRetur(nominalPromoRetur);
                retur.setTotalJumlahRetur(totalJumlah);
                retur.setTotalPengembalian(totalPengembalian);
                returDetailRepository.saveAll(detailList);

                // Jika status berubah menjadi lunas, kembalikan stok
                if (isTransitionToSelesai && "penjualan".equalsIgnoreCase(retur.getTipeRetur())) {
                        log.info("Status retur menjadi 'Lunas', mencatat pengembalian stok (retur penjualan)...");
                        for (ReturDetail detail : detailList) {
                                if (detail.getBarang() != null) {
                                        stokService.recordStokLog(
                                                        detail.getBarang().getId(),
                                                        detail.getJumlah(), // Positif = stok masuk kembali dari
                                                                            // pelanggan
                                                        null,
                                                        "RETUR_PENJUALAN",
                                                        retur.getId(),
                                                        perusahaanId,
                                                        cabangId,
                                                        userId);
                                }
                        }
                } else if (isTransitionToSelesai && "pembelian".equalsIgnoreCase(retur.getTipeRetur())) {
                        log.info("Status retur menjadi 'Lunas', mencatat pengurangan stok (retur pembelian ke supplier)...");
                        for (ReturDetail detail : detailList) {
                                if (detail.getBarang() != null) {
                                        stokService.recordStokLog(
                                                        detail.getBarang().getId(),
                                                        -detail.getJumlah(), // Negatif = stok keluar dikembalikan ke
                                                                             // supplier
                                                        null,
                                                        "RETUR_PEMBELIAN",
                                                        retur.getId(),
                                                        perusahaanId,
                                                        cabangId,
                                                        userId);
                                }
                        }
                }

                Retur updated = returRepository.save(retur);
                log.info("Retur berhasil diupdate: {}", updated.getNoFaktur());

                // Saat retur menjadi lunas, catat pengembalian dana ke payment engine → mutasi kas.
                // Retur penjualan: refund ke pelanggan (KELUAR). Retur pembelian: dana dari supplier (MASUK).
                if (isTransitionToSelesai) {
                        postPengembalianRetur(updated, request.getAkunKasId(), perusahaanId, cabangId);
                }

                publishReportEvent(perusahaanId, cabangId,
                                updated.getTanggalRetur() != null ? updated.getTanggalRetur().toLocalDate() : LocalDate.now());
                return mapToResponse(updated);
        }

        /** Catat pengembalian dana retur ke payment engine sesuai tipe retur. */
        private void postPengembalianRetur(Retur retur, Long akunKasIdReq, Long perusahaanId, Long cabangId) {
                BigDecimal total = retur.getTotalPengembalian();
                if (total == null || total.signum() <= 0) return; // tidak ada dana yang berpindah
                boolean isJual = "penjualan".equalsIgnoreCase(retur.getTipeRetur());
                String referensiTipe = isJual
                                ? com.bengkel.mitra_bengkel.constant.KasConstant.ReferensiTipe.RETUR_JUAL
                                : com.bengkel.mitra_bengkel.constant.KasConstant.ReferensiTipe.RETUR_BELI;
                String arah = isJual
                                ? com.bengkel.mitra_bengkel.constant.KasConstant.Arah.KELUAR
                                : com.bengkel.mitra_bengkel.constant.KasConstant.Arah.MASUK;
                pembayaranService.postSatuMetode(referensiTipe, retur.getId(), arah, total,
                                retur.getMetodePengembalian(), akunKasIdReq,
                                "Retur " + retur.getNoFaktur(), perusahaanId, cabangId);
        }

        // ───────────── DELETE (hard) ─────────────

        public Boolean deleteRetur(Long id, Long perusahaanId) {
                log.info("Menghapus retur beserta detailnya ID: {}", id);
                Retur retur = returRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFoundException("Retur tidak ditemukan"));
                if (!retur.getPerusahaan().getId().equals(perusahaanId)) {
                        throw new ResourceNotFoundException("Retur tidak ditemukan");
                }

                if ("lunas".equalsIgnoreCase(retur.getStatusRetur())
                                || "selesai".equalsIgnoreCase(retur.getStatusRetur())) {
                        throw new BusinessException("Retur dengan status lunas/selesai tidak dapat dihapus");
                }

                LocalDate tanggal = retur.getTanggalRetur() != null ? retur.getTanggalRetur().toLocalDate() : null;
                Long cabangId = retur.getCabang() != null ? retur.getCabang().getId() : null;

                // Hapus detail terlebih dahulu
                returDetailRepository.deleteAll(returDetailRepository.findAllByReturId(id));
                // Hapus retur utama
                returRepository.delete(retur);
                publishReportEvent(perusahaanId, cabangId, tanggal);
                return true;
        }

        // ───────────── PRIVATE HELPERS ─────────────

        /**
         * Porsi promo penjualan yang menempel pada item yang diretur, proporsional
         * terhadap nominal promo asli sesuai jenis/target promo. Hanya untuk retur
         * penjualan. Juga menyimpan snapshot promoId & promoNama pada retur bila ada.
         */
        private BigDecimal computePromoRetur(String tipeRetur, List<ReturDetail> detailList, Long perusahaanId,
                        Retur retur) {
                if (!"penjualan".equalsIgnoreCase(tipeRetur) || detailList.isEmpty()) {
                        return BigDecimal.ZERO;
                }
                PenjualanDetail anyPd = detailList.get(0).getPenjualanDetail();
                Penjualan penjualan = anyPd != null ? anyPd.getPenjualan() : null;
                if (penjualan == null) {
                        return BigDecimal.ZERO;
                }
                Long promoId = penjualan.getPromoId();
                BigDecimal nominalPromo = penjualan.getNominalPromo();
                if (promoId == null || nominalPromo == null || nominalPromo.signum() <= 0) {
                        return BigDecimal.ZERO;
                }
                Promo promo = promoRepository.findByIdAndPerusahaanId(promoId, perusahaanId).orElse(null);
                if (promo == null) {
                        return BigDecimal.ZERO;
                }

                List<PromoProrateUtil.QItem> original = new ArrayList<>();
                if (penjualan.getPenjualanDetails() != null) {
                        for (PenjualanDetail pd : penjualan.getPenjualanDetails()) {
                                BigDecimal harga = pd.getHargaBarangSnapshot() != null ? pd.getHargaBarangSnapshot()
                                                : BigDecimal.ZERO;
                                BigDecimal sub = harga.multiply(
                                                BigDecimal.valueOf(pd.getJumlah() != null ? pd.getJumlah() : 0));
                                original.add(new PromoProrateUtil.QItem(PromoTargetType.PRODUCT,
                                                pd.getBarang() != null ? pd.getBarang().getId() : null, sub));
                        }
                }
                List<PromoProrateUtil.QItem> refunded = new ArrayList<>();
                for (ReturDetail rd : detailList) {
                        refunded.add(new PromoProrateUtil.QItem(PromoTargetType.PRODUCT,
                                        rd.getBarang() != null ? rd.getBarang().getId() : null,
                                        rd.getSubtotalSnapshot()));
                }

                retur.setPromoId(promoId);
                retur.setPromoNama(penjualan.getPromoNama());
                return PromoProrateUtil.prorate(promo, nominalPromo, original, refunded);
        }

        private List<ReturDetail> buildDetailList(Retur retur, String tipeRetur, Long referensiId,
                        List<CreateReturRequest.ReturDetailItem> items, Long excludeReturId) {

                List<ReturDetail> detailList = new ArrayList<>();

                for (CreateReturRequest.ReturDetailItem item : items) {
                        if ("penjualan".equalsIgnoreCase(tipeRetur)) {
                                PenjualanDetail penjualanDetail = penjualanDetailRepository.findById(item.getDetailId())
                                                .orElseThrow(() -> new ResourceNotFoundException(
                                                                "PenjualanDetail ID " + item.getDetailId()
                                                                                + " tidak ditemukan"));

                                if (!penjualanDetail.getPenjualan().getId().equals(referensiId)) {
                                        throw new BusinessException("PenjualanDetail ID " + item.getDetailId()
                                                        + " tidak termasuk dalam penjualan ini");
                                }

                                // Validasi jumlah retur tidak melebihi jumlah beli
                                int alreadyRefunded = excludeReturId != null
                                                ? returDetailRepository.sumJumlahByPenjualanDetailIdExcludingRetur(
                                                                item.getDetailId(),
                                                                excludeReturId)
                                                : returDetailRepository
                                                                .sumJumlahByPenjualanDetailId(item.getDetailId());

                                if (alreadyRefunded + item.getJumlah() > penjualanDetail.getJumlah()) {
                                        List<ReturDetail> previousReturs = excludeReturId != null
                                                        ? returDetailRepository
                                                                        .findAllByPenjualanDetailIdExcludingRetur(
                                                                                        item.getDetailId(),
                                                                                        excludeReturId)
                                                        : returDetailRepository
                                                                        .findAllByPenjualanDetailId(item.getDetailId());

                                        String prevInfo = formatPreviousReturInfo(previousReturs);
                                        throw new BusinessException(
                                                        "Total retur barang '" + penjualanDetail.getNamaBarangSnapshot()
                                                                        + "' melebihi jumlah yang dibeli ("
                                                                        + penjualanDetail.getJumlah() + ")" + prevInfo);
                                }

                                BigDecimal harga = penjualanDetail.getHargaBarangSnapshot() != null
                                                ? penjualanDetail.getHargaBarangSnapshot()
                                                : BigDecimal.ZERO;
                                BigDecimal subtotal = harga.multiply(BigDecimal.valueOf(item.getJumlah()));

                                ReturDetail detail = new ReturDetail();
                                detail.setRetur(retur);
                                detail.setBarang(penjualanDetail.getBarang());
                                detail.setPenjualanDetail(penjualanDetail);
                                detail.setJumlah(item.getJumlah());
                                detail.setNamaBarangSnapshot(penjualanDetail.getNamaBarangSnapshot());
                                detail.setHargaSatuanSnapshot(harga);
                                detail.setSubtotalSnapshot(subtotal);
                                detail.setAlasanRetur(item.getAlasanRetur());
                                detailList.add(detail);

                        } else if ("pembelian".equalsIgnoreCase(tipeRetur)) {
                                PembelianDetail pembelianDetail = pembelianDetailRepository.findById(item.getDetailId())
                                                .orElseThrow(() -> new ResourceNotFoundException(
                                                                "PembelianDetail ID " + item.getDetailId()
                                                                                + " tidak ditemukan"));

                                if (!pembelianDetail.getPembelian().getId().equals(referensiId)) {
                                        throw new BusinessException("PembelianDetail ID " + item.getDetailId()
                                                        + " tidak termasuk dalam pembelian ini");
                                }

                                int alreadyRefunded = excludeReturId != null
                                                ? returDetailRepository.sumJumlahByPembelianDetailIdExcludingRetur(
                                                                item.getDetailId(),
                                                                excludeReturId)
                                                : returDetailRepository
                                                                .sumJumlahByPembelianDetailId(item.getDetailId());

                                if (alreadyRefunded + item.getJumlah() > pembelianDetail.getJumlah()) {
                                        List<ReturDetail> previousReturs = excludeReturId != null
                                                        ? returDetailRepository
                                                                        .findAllByPembelianDetailIdExcludingRetur(
                                                                                        item.getDetailId(),
                                                                                        excludeReturId)
                                                        : returDetailRepository
                                                                        .findAllByPembelianDetailId(item.getDetailId());

                                        String prevInfo = formatPreviousReturInfo(previousReturs);
                                        throw new BusinessException(
                                                        "Total retur barang '" + pembelianDetail.getNamaBarangSnapshot()
                                                                        + "' melebihi jumlah yang dibeli ("
                                                                        + pembelianDetail.getJumlah() + ")" + prevInfo);
                                }

                                BigDecimal harga = pembelianDetail.getHargaBarangSnapshot() != null
                                                ? pembelianDetail.getHargaBarangSnapshot()
                                                : pembelianDetail.getHargaBeli();
                                BigDecimal subtotal = harga.multiply(BigDecimal.valueOf(item.getJumlah()));

                                ReturDetail detail = new ReturDetail();
                                detail.setRetur(retur);
                                detail.setBarang(pembelianDetail.getBarang());
                                detail.setPembelianDetail(pembelianDetail);
                                detail.setJumlah(item.getJumlah());
                                detail.setNamaBarangSnapshot(pembelianDetail.getNamaBarangSnapshot());
                                detail.setHargaSatuanSnapshot(harga);
                                detail.setSubtotalSnapshot(subtotal);
                                detail.setAlasanRetur(item.getAlasanRetur());
                                detailList.add(detail);

                        } else {
                                throw new BusinessException(
                                                "Tipe retur tidak valid: " + tipeRetur
                                                                + ". Harus 'penjualan' atau 'pembelian'");
                        }
                }

                return detailList;
        }

        /**
         * Konversi UpdateReturRequest.ReturDetailItem →
         * CreateReturRequest.ReturDetailItem
         * agar buildDetailList dapat digunakan kembali.
         */
        private List<CreateReturRequest.ReturDetailItem> mapUpdateToDetailItems(
                        List<UpdateReturRequest.ReturDetailItem> items) {
                return items.stream().map(i -> {
                        CreateReturRequest.ReturDetailItem item = new CreateReturRequest.ReturDetailItem();
                        item.setDetailId(i.getDetailId());
                        item.setJumlah(i.getJumlah());
                        item.setAlasanRetur(i.getAlasanRetur());
                        return item;
                }).collect(Collectors.toList());
        }

        private BigDecimal fetchMasterDataValue(Long perusahaanId, String key) {
                Optional<MasterData> opt = masterDataRepository.findFirstByPerusahaanIdAndKey(perusahaanId, key);
                if (!opt.isPresent()) {
                        opt = masterDataRepository.findFirstByPerusahaanIdIsNullAndKey(key);
                }
                if (opt.isPresent()) {
                        try {
                                return new BigDecimal(opt.get().getValue());
                        } catch (NumberFormatException e) {
                                log.warn("Nilai {} dari master_data tidak valid: {}", key, opt.get().getValue());
                        }
                }
                return BigDecimal.ZERO;
        }

        private String formatPreviousReturInfo(List<ReturDetail> previousReturs) {
                if (previousReturs == null || previousReturs.isEmpty()) {
                        return "";
                }
                return " (Sudah diretur sebelumnya: " +
                                previousReturs.stream()
                                                .map(rd -> {
                                                        String noFaktur = (rd.getRetur() != null)
                                                                        ? rd.getRetur().getNoFaktur()
                                                                        : "???";
                                                        return noFaktur + " [" + rd.getJumlah() + "]";
                                                })
                                                .collect(Collectors.joining(", "))
                                + ")";
        }

        // ───────────── MAPPER ─────────────

        private ReturResponse mapToResponse(Retur r) {
                List<ReturDetail> details = returDetailRepository.findAllByReturId(r.getId());

                List<ReturResponse.ReturDetailResponse> detailResponses = details.stream()
                                .map(d -> ReturResponse.ReturDetailResponse.builder()
                                                .id(d.getId())
                                                .barangId(d.getBarang() != null ? d.getBarang().getId() : null)
                                                .namaBarangSnapshot(d.getNamaBarangSnapshot())
                                                .hargaSatuanSnapshot(d.getHargaSatuanSnapshot())
                                                .subtotalSnapshot(d.getSubtotalSnapshot())
                                                .jumlah(d.getJumlah())
                                                .alasanRetur(d.getAlasanRetur())
                                                .penjualanDetailId(d.getPenjualanDetail() != null
                                                                ? d.getPenjualanDetail().getId()
                                                                : null)
                                                .pembelianDetailId(d.getPembelianDetail() != null
                                                                ? d.getPembelianDetail().getId()
                                                                : null)
                                                .build())
                                .collect(Collectors.toList());

                return ReturResponse.builder()
                                .id(r.getId())
                                .noFaktur(r.getNoFaktur())
                                .tanggalRetur(r.getTanggalRetur())
                                .pelangganId(r.getPelanggan() != null ? r.getPelanggan().getId() : null)
                                .namaPelanggan(r.getPelanggan() != null ? r.getPelanggan().getNama() : null)
                                .supplierId(r.getSupplier() != null ? r.getSupplier().getId() : null)
                                .namaSupplier(r.getSupplier() != null ? r.getSupplier().getNamaSupplier() : null)
                                .tipeRetur(r.getTipeRetur())
                                .referensiId(r.getReferensiId())
                                .referensiKode(r.getReferensiKode())
                                .totalJumlahRetur(r.getTotalJumlahRetur())
                                .potonganRetur(r.getPotonganRetur())
                                .persenPotonganRetur(r.getPersenPotonganRetur())
                                .persenPajakRetur(r.getPersenPajakRetur())
                                .pajakRetur(r.getPajakRetur())
                                .alasanRetur(r.getAlasanRetur())
                                .statusRetur(r.getStatusRetur())
                                .metodePengembalian(r.getMetodePengembalian())
                                .totalPengembalian(r.getTotalPengembalian())
                                .promoId(r.getPromoId())
                                .promoNama(r.getPromoNama())
                                .nominalPromoRetur(r.getNominalPromoRetur())
                                .perusahaanId(r.getPerusahaan() != null ? r.getPerusahaan().getId() : null)
                                .cabangId(r.getCabang() != null ? r.getCabang().getId() : null)
                                .createdBy(r.getCreatedBy())
                                .updatedBy(r.getUpdatedBy())
                                .createdAt(r.getCreatedAt())
                                .updatedAt(r.getUpdatedAt())
                                .details(detailResponses)
                                .build();
        }
}