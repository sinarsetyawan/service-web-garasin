package com.bengkel.mitra_bengkel.service.scheduler;

import com.bengkel.mitra_bengkel.constant.PlatformStatus;
import com.bengkel.mitra_bengkel.dto.tagihan_platform.TagihanAggregation;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.TagihanPlatform;
import com.bengkel.mitra_bengkel.entity.TagihanPlatformDetail;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.PenjualanRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.TagihanPlatformDetailRepository;
import com.bengkel.mitra_bengkel.repository.TagihanPlatformRepository;
import com.bengkel.mitra_bengkel.repository.TransaksiRepository;
import com.bengkel.mitra_bengkel.service.PerusahaanService;
import com.bengkel.mitra_bengkel.service.PlatformLifecycleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Memproses pembuatan tagihan satu perusahaan dalam transaksi terpisah
 * (REQUIRES_NEW), sehingga kegagalan satu perusahaan tidak me-rollback invoice
 * perusahaan lain dalam batch yang sama.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TagihanInvoiceProcessor {

    private final PerusahaanRepository perusahaanRepository;
    private final TagihanPlatformRepository tagihanPlatformRepository;
    private final TagihanPlatformDetailRepository tagihanPlatformDetailRepository;
    private final TransaksiRepository transaksiRepository;
    private final PenjualanRepository penjualanRepository;
    private final CabangRepository cabangRepository;
    private final PlatformLifecycleService platformLifecycleService;
    private final PerusahaanService perusahaanService;

    public enum Outcome {
        GENERATED, SKIPPED
    }

    /**
     * Hasil pemrosesan satu perusahaan. {@code tagihan} hanya terisi saat
     * {@link Outcome#GENERATED}, dipakai pemanggil untuk mengirim email tagihan
     * setelah transaksi commit.
     */
    public record GenerateResult(Outcome outcome, TagihanPlatform tagihan) {
        static GenerateResult skipped() {
            return new GenerateResult(Outcome.SKIPPED, null);
        }
    }

    /**
     * Konteks billing yang dihitung sekali per run dan dipakai bersama untuk
     * semua perusahaan.
     */
    public record BillingContext(
            LocalDate today,
            int todayDay,
            LocalDateTime startDate,
            LocalDateTime endDate,
            int billMonth,
            int billYear,
            LocalDate jatuhTempo,
            String yymmdd,
            BigDecimal defaultFeePlatform) {
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public GenerateResult generateForPerusahaan(Long perusahaanId, BillingContext ctx) {
        Perusahaan perusahaan = perusahaanRepository.findById(perusahaanId).orElse(null);
        if (perusahaan == null) {
            return GenerateResult.skipped();
        }

        // Tidak buat tagihan untuk perusahaan yang sudah TERMINATED
        if (PlatformStatus.TERMINATED.equals(perusahaan.getStatusPlatform())) {
            return GenerateResult.skipped();
        }

        // Tentukan billingDay perusahaan ini
        Integer billingDay = perusahaan.getBillingDay();
        boolean isFirstInvoice = false;

        if (billingDay == null) {
            // Belum punya billingDay: perusahaan baru dalam masa TRIAL
            // Cek apakah hari ini adalah hari trialEndedAt (tagihan pertama)
            LocalDateTime trialEnded = perusahaan.getTrialEndedAt();
            if (trialEnded == null) {
                return GenerateResult.skipped(); // perusahaan admin tanpa trial, billingDay diset di createPerusahaan
            }
            if (trialEnded.toLocalDate().equals(ctx.today())) {
                // Hari ini = akhir trial → set billingDay & buat tagihan pertama
                billingDay = platformLifecycleService.resolveBillingDay(trialEnded);
                perusahaan.setBillingDay(billingDay);
                isFirstInvoice = true;
            } else {
                return GenerateResult.skipped(); // trial belum selesai
            }
        }

        // Bukan hari billing → lewati (kecuali tagihan pertama saat trial berakhir,
        // di mana billingDay bisa terkapped 28 sementara hari ini 29/30/31)
        if (!isFirstInvoice && ctx.todayDay() != billingDay) {
            return GenerateResult.skipped();
        }

        // Guard duplikat: tagihan bulan ini sudah ada?
        if (tagihanPlatformRepository.existsByPerusahaanIdAndPeriodeBulanAndPeriodeTahun(
                perusahaan.getId(), ctx.billMonth(), ctx.billYear())) {
            log.debug("Invoice sudah ada untuk Perusahaan ID: {} bulan {}/{}",
                    perusahaan.getId(), ctx.billMonth(), ctx.billYear());
            return GenerateResult.skipped();
        }

        // Pastikan kode langganan ada
        String kodeLangganan = perusahaanService.ensureKodeLangganan(perusahaan);

        // Simpan perubahan billingDay / kodeLangganan sebelum buat tagihan
        perusahaanRepository.saveAndFlush(perusahaan);

        // Nomor invoice: kodeLangganan + yymmdd + counter
        String prefix = kodeLangganan + ctx.yymmdd();
        int count = tagihanPlatformRepository.countByInvoiceNumberStartingWith(prefix);
        String invoiceNumber = String.format("%s%04d", prefix, count + 1);

        // Agregasi transaksi periode 1 bulan ke belakang
        List<TagihanAggregation> transaksiAgg = transaksiRepository
                .aggregateByCabangAndStatusPembayaran(perusahaan.getId(), ctx.startDate(), ctx.endDate());
        List<TagihanAggregation> penjualanAgg = penjualanRepository
                .aggregateByCabangAndStatusPembayaran(perusahaan.getId(), ctx.startDate(), ctx.endDate());

        long totalTransaksi = 0;
        BigDecimal totalFeePlatform = BigDecimal.ZERO;
        for (TagihanAggregation row : transaksiAgg) {
            totalTransaksi += row.getJumlahTransaksi();
            totalFeePlatform = totalFeePlatform.add(row.getTotalFeePlatform());
        }
        for (TagihanAggregation row : penjualanAgg) {
            totalTransaksi += row.getJumlahTransaksi();
            totalFeePlatform = totalFeePlatform.add(row.getTotalFeePlatform());
        }
        // Fee platform diberlakukan sebagai floor: minimal sebesar defaultFeePlatform
        if (totalFeePlatform.compareTo(ctx.defaultFeePlatform()) < 0) {
            totalFeePlatform = ctx.defaultFeePlatform();
        }

        TagihanPlatform tagihan = TagihanPlatform.builder()
                .perusahaan(perusahaan)
                .periodeBulan(ctx.billMonth())
                .periodeTahun(ctx.billYear())
                .jatuhTempo(ctx.jatuhTempo())
                .invoiceNumber(invoiceNumber)
                .totalTransaksi((int) totalTransaksi)
                .totalFeePlatform(totalFeePlatform)
                .status("pending")
                .build();

        tagihanPlatformRepository.saveAndFlush(tagihan);
        saveTagihanDetails(tagihan, transaksiAgg);
        saveTagihanDetails(tagihan, penjualanAgg);

        log.info("Invoice {} dibuat untuk Perusahaan ID: {} | transaksi={}, fee={}",
                invoiceNumber, perusahaan.getId(), totalTransaksi, totalFeePlatform);
        return new GenerateResult(Outcome.GENERATED, tagihan);
    }

    private void saveTagihanDetails(TagihanPlatform tagihan, List<TagihanAggregation> aggregations) {
        for (TagihanAggregation row : aggregations) {
            Cabang cabang = cabangRepository.getReferenceById(row.getCabangId());
            TagihanPlatformDetail detail = TagihanPlatformDetail.builder()
                    .tagihanPlatform(tagihan)
                    .cabang(cabang)
                    .statusTransaksi(row.getStatusPembayaran())
                    .jumlahTransaksi(row.getJumlahTransaksi().intValue())
                    .totalPembayaran(row.getTotalPembayaran())
                    .feePlatform(row.getTotalFeePlatform())
                    .build();
            tagihanPlatformDetailRepository.save(detail);
        }
    }
}
