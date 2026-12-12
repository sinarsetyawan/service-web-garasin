package com.bengkel.mitra_bengkel.service.scheduler;

import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.TagihanPlatform;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.TagihanPlatformRepository;
import com.bengkel.mitra_bengkel.repository.MasterDataRepository;
import com.bengkel.mitra_bengkel.entity.MasterData;
import com.bengkel.mitra_bengkel.constant.PlatformStatus;
import com.bengkel.mitra_bengkel.service.EmailService;
import com.bengkel.mitra_bengkel.service.PlatformLifecycleService;
import com.bengkel.mitra_bengkel.service.scheduler.TagihanInvoiceProcessor.BillingContext;
import com.bengkel.mitra_bengkel.service.scheduler.TagihanInvoiceProcessor.GenerateResult;
import com.bengkel.mitra_bengkel.service.scheduler.TagihanInvoiceProcessor.Outcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TagihanSchedulerService {

    private final PerusahaanRepository perusahaanRepository;
    private final TagihanPlatformRepository tagihanPlatformRepository;
    private final MasterDataRepository masterDataRepository;
    private final PlatformLifecycleService platformLifecycleService;
    private final TagihanInvoiceProcessor invoiceProcessor;
    private final EmailService emailService;

    @Scheduled(cron = "${scheduler.tagihan.generate.cron:0 5 1 * * ?}", zone = "Asia/Jakarta")
    public void generateInvoice() {
        log.info("Starting daily per-company invoice generation.");
        List<Perusahaan> perusahaanList = perusahaanRepository.findAll();
        LocalDate today = LocalDate.now();
        int todayDay = today.getDayOfMonth();

        // Periode transaksi: 1 bulan ke belakang dari hari ini
        LocalDateTime startDate = today.minusMonths(1).atStartOfDay();
        LocalDateTime endDate = today.atStartOfDay(); // eksklusif

        // Tagihan bulan/tahun ini = bulan satu bulan lalu (karena periode tagihan mundur 1 bulan)
        int billMonth = today.minusMonths(1).getMonthValue();
        int billYear  = today.minusMonths(1).getYear();
        LocalDate jatuhTempo = today.plusDays(7);
        String yymmdd = today.format(DateTimeFormatter.ofPattern("yyMMdd"));

        // Fee platform minimum dari MasterData, fallback 20000
        BigDecimal defaultFeePlatform = new BigDecimal("50000.00");
        List<MasterData> feeDataList = masterDataRepository.findByKey("fee_platform_bill");
        if (!feeDataList.isEmpty() && feeDataList.get(0).getValue() != null) {
            try {
                defaultFeePlatform = new BigDecimal(feeDataList.get(0).getValue().trim());
            } catch (NumberFormatException e) {
                log.warn("Invalid fee_platform_bill value in master_data: {}", feeDataList.get(0).getValue());
            }
        }

        BillingContext ctx = new BillingContext(
                today, todayDay, startDate, endDate, billMonth, billYear, jatuhTempo, yymmdd, defaultFeePlatform);

        int generated = 0;
        int skipped = 0;
        for (Perusahaan perusahaan : perusahaanList) {
            Long perusahaanId = perusahaan.getId();
            try {
                // Tiap perusahaan diproses dalam transaksi terpisah (REQUIRES_NEW) agar
                // kegagalan satu perusahaan tidak me-rollback invoice perusahaan lain.
                GenerateResult result = invoiceProcessor.generateForPerusahaan(perusahaanId, ctx);
                if (result.outcome() == Outcome.GENERATED) {
                    generated++;
                    sendTagihanEmail(perusahaan, result.tagihan());
                } else {
                    skipped++;
                }
            } catch (Exception e) {
                log.error("Gagal membuat invoice untuk Perusahaan ID: {}", perusahaanId, e);
                skipped++;
            }
        }
        log.info("Daily invoice generation selesai: {} dibuat, {} dilewati.", generated, skipped);
    }

    /**
     * Kirim email tagihan ke email pemilik perusahaan. Dipanggil setelah transaksi
     * pembuatan invoice (REQUIRES_NEW) commit, sehingga email hanya terkirim untuk
     * invoice yang benar-benar tersimpan. Pengiriman bersifat @Async & fire-and-forget.
     */
    private void sendTagihanEmail(Perusahaan perusahaan, TagihanPlatform tagihan) {
        String emailOwner = perusahaan.getEmailOwner();
        if (emailOwner == null || emailOwner.isBlank()) {
            log.warn("Perusahaan ID: {} tidak punya email_owner, email tagihan {} dilewati.",
                    perusahaan.getId(), tagihan.getInvoiceNumber());
            return;
        }
        emailService.sendTagihanPlatformEmail(
                emailOwner,
                perusahaan.getNamaPerusahaan(),
                tagihan.getInvoiceNumber(),
                tagihan.getPeriodeBulan(),
                tagihan.getPeriodeTahun(),
                tagihan.getTotalTransaksi(),
                tagihan.getTotalFeePlatform(),
                tagihan.getJatuhTempo());
    }

    @Scheduled(cron = "${scheduler.tagihan.overdue.cron:0 0 1 * * ?}", zone = "Asia/Jakarta")
    @Transactional
    public void checkOverdueInvoices() {
        log.info("Starting platform lifecycle update (overdue invoices & status transitions).");
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // 1. Tagihan 'pending' yang sudah lewat jatuh tempo -> tandai overdue.
        // Jika perusahaannya masih ACTIVE, mulai cascade dari tanggal jatuh tempo.
        List<TagihanPlatform> overdueInvoices = tagihanPlatformRepository
                .findByStatusAndJatuhTempoBefore("pending", today);

        int newlyOverdue = 0;
        for (TagihanPlatform tagihan : overdueInvoices) {
            tagihan.setStatus("overdue");
            tagihanPlatformRepository.save(tagihan);

            Perusahaan perusahaan = tagihan.getPerusahaan();
            if (perusahaan != null && PlatformStatus.ACTIVE.equals(perusahaan.getStatusPlatform())) {
                platformLifecycleService.applyOverdueSchedule(perusahaan, tagihan.getJatuhTempo());
                perusahaanRepository.save(perusahaan);
                log.info("Perusahaan ID: {} masuk masa GRACE_PERIOD karena tagihan {} overdue.",
                        perusahaan.getId(), tagihan.getInvoiceNumber());
                newlyOverdue++;
            }
        }

        // 2. Geser status_platform semua perusahaan yang sedang dalam cascade (bukan ACTIVE)
        // sesuai perbandingan tanggal saat ini.
        List<Perusahaan> nonActive = perusahaanRepository.findByStatusPlatformNot(PlatformStatus.ACTIVE);
        int transitioned = 0;
        for (Perusahaan perusahaan : nonActive) {
            String newStatus = platformLifecycleService.evaluateStatus(perusahaan, now);
            if (newStatus != null && !newStatus.equals(perusahaan.getStatusPlatform())) {
                log.info("Perusahaan ID: {} status_platform {} -> {}", perusahaan.getId(),
                        perusahaan.getStatusPlatform(), newStatus);
                perusahaan.setStatusPlatform(newStatus);
                perusahaanRepository.save(perusahaan);
                transitioned++;
            }
        }

        log.info("Platform lifecycle update completed. {} tagihan overdue baru, {} perusahaan berpindah status.",
                newlyOverdue, transitioned);
    }
}
