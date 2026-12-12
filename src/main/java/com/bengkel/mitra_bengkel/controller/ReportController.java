package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.response.CabangCompareDto.CabangComparePoint;
import com.bengkel.mitra_bengkel.dto.response.CabangCompareDto.CabangCompareSeries;
import com.bengkel.mitra_bengkel.dto.response.TopItemDto;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.report.DailyReport;
import com.bengkel.mitra_bengkel.entity.report.MonthlyReport;
import com.bengkel.mitra_bengkel.entity.report.ReportBase;
import com.bengkel.mitra_bengkel.entity.report.YearlyReport;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.DailyReportRepository;
import com.bengkel.mitra_bengkel.repository.MonthlyReportRepository;
import com.bengkel.mitra_bengkel.repository.YearlyReportRepository;
import com.bengkel.mitra_bengkel.service.report.ReportConsolidator;
import com.bengkel.mitra_bengkel.service.report.ReportTopService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Report API", description = "Laporan agregat (daily / monthly / yearly) untuk Owner")
public class ReportController {

    private final DailyReportRepository dailyReportRepository;
    private final MonthlyReportRepository monthlyReportRepository;
    private final YearlyReportRepository yearlyReportRepository;
    private final CabangRepository cabangRepository;
    private final ReportConsolidator reportConsolidator;
    private final ReportTopService reportTopService;
    private final TenantResolver tenantResolver;

    /** cabangId == 0 (dari frontend) berarti gabungan seluruh cabang. */
    private static boolean isAllCabang(Long cabangId) {
        return cabangId != null && cabangId == 0L;
    }

    @GetMapping("/daily")
    @JwtRequired(permissions = {"MENU_REPORT_DAILY"})
    @Operation(summary = "Laporan harian", description = "Snapshot agregat harian per perusahaan + cabang")
    public ResponseEntity<BaseResponse<DailyReport>> getDaily(
            @RequestParam(value = "date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        if (isAllCabang(cabangId)) {
            List<DailyReport> rows = dailyReportRepository
                    .findByPerusahaanIdAndTanggalBetween(perusahaanId, date, date);
            DailyReport consolidated = reportConsolidator.consolidate(rows, emptyDaily(perusahaanId, null, date));
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan harian (gabungan cabang)", consolidated));
        }

        Long cabangIdResolved = cabangId != null ? cabangId : tenantResolver.currentCabangId();
        if (cabangIdResolved == null) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "cabangId wajib disertakan"));
        }

        DailyReport report = dailyReportRepository
                .findByPerusahaanIdAndCabangIdAndTanggal(perusahaanId, cabangIdResolved, date)
                .orElseGet(() -> emptyDaily(perusahaanId, cabangIdResolved, date));
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan harian", report));
    }

    @GetMapping("/monthly")
    @JwtRequired(permissions = {"MENU_REPORT_MONTHLY"})
    @Operation(summary = "Laporan bulanan", description = "Snapshot agregat bulanan per perusahaan + cabang")
    public ResponseEntity<BaseResponse<MonthlyReport>> getMonthly(
            @RequestParam(value = "month") String month,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        LocalDate firstOfMonth;
        try {
            YearMonth ym = YearMonth.parse(month);
            firstOfMonth = ym.atDay(1);
        } catch (DateTimeParseException ex) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "Format month harus YYYY-MM"));
        }

        if (isAllCabang(cabangId)) {
            List<MonthlyReport> rows = monthlyReportRepository
                    .findByPerusahaanIdAndPeriodeBulan(perusahaanId, firstOfMonth);
            MonthlyReport consolidated = reportConsolidator.consolidate(rows, emptyMonthly(perusahaanId, null, firstOfMonth));
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan bulanan (gabungan cabang)", consolidated));
        }

        Long cabangIdResolved = cabangId != null ? cabangId : tenantResolver.currentCabangId();
        if (cabangIdResolved == null) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "cabangId wajib disertakan"));
        }

        MonthlyReport report = monthlyReportRepository
                .findByPerusahaanIdAndCabangIdAndPeriodeBulan(perusahaanId, cabangIdResolved, firstOfMonth)
                .orElseGet(() -> emptyMonthly(perusahaanId, cabangIdResolved, firstOfMonth));
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan bulanan", report));
    }

    @GetMapping("/yearly")
    @JwtRequired(permissions = {"MENU_REPORT_YEARLY"})
    @Operation(summary = "Laporan tahunan", description = "Snapshot agregat tahunan per perusahaan + cabang")
    public ResponseEntity<BaseResponse<YearlyReport>> getYearly(
            @RequestParam(value = "year") Integer year,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        LocalDate firstOfYear = Year.of(year).atMonth(Month.JANUARY).atDay(1);

        if (isAllCabang(cabangId)) {
            List<YearlyReport> rows = yearlyReportRepository
                    .findByPerusahaanIdAndPeriodeTahun(perusahaanId, firstOfYear);
            YearlyReport consolidated = reportConsolidator.consolidate(rows, emptyYearly(perusahaanId, null, firstOfYear));
            return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan tahunan (gabungan cabang)", consolidated));
        }

        Long cabangIdResolved = cabangId != null ? cabangId : tenantResolver.currentCabangId();
        if (cabangIdResolved == null) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "cabangId wajib disertakan"));
        }

        YearlyReport report = yearlyReportRepository
                .findByPerusahaanIdAndCabangIdAndPeriodeTahun(perusahaanId, cabangIdResolved, firstOfYear)
                .orElseGet(() -> emptyYearly(perusahaanId, cabangIdResolved, firstOfYear));
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil laporan tahunan", report));
    }

    @GetMapping("/top-barang")
    @JwtRequired(permissions = {"MENU_REPORT_DAILY", "MENU_REPORT_MONTHLY", "MENU_REPORT_YEARLY"})
    @Operation(summary = "Top barang terjual", description = "Ranking barang (servis + penjualan) by kuantitas pada rentang tanggal")
    public ResponseEntity<BaseResponse<List<TopItemDto>>> getTopBarang(
            @RequestParam(value = "start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(value = "end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(value = "cabangId", required = false) Long cabangId,
            @RequestParam(value = "limit", required = false, defaultValue = "10") int limit) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        Long cabangIdResolved = resolveTopCabang(cabangId);
        List<TopItemDto> data = reportTopService.topBarang(perusahaanId, cabangIdResolved, start, end, limit);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil top barang terjual", data));
    }

    @GetMapping("/top-layanan")
    @JwtRequired(permissions = {"MENU_REPORT_DAILY", "MENU_REPORT_MONTHLY", "MENU_REPORT_YEARLY"})
    @Operation(summary = "Top layanan tersering", description = "Ranking layanan by frekuensi pada rentang tanggal")
    public ResponseEntity<BaseResponse<List<TopItemDto>>> getTopLayanan(
            @RequestParam(value = "start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(value = "end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(value = "cabangId", required = false) Long cabangId,
            @RequestParam(value = "limit", required = false, defaultValue = "10") int limit) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }
        Long cabangIdResolved = resolveTopCabang(cabangId);
        List<TopItemDto> data = reportTopService.topLayanan(perusahaanId, cabangIdResolved, start, end, limit);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil top layanan", data));
    }

    /** Untuk top-N: cabangId 0/null = semua cabang; selain itu pakai cabang yang diminta. */
    private Long resolveTopCabang(Long cabangId) {
        if (isAllCabang(cabangId)) return null;
        return cabangId != null ? cabangId : tenantResolver.currentCabangId();
    }

    @GetMapping("/trend")
    @JwtRequired(permissions = {"MENU_REPORT_GRAFIK"})
    @Operation(summary = "Tren laporan (time-series)",
            description = "Deret pendapatan & jumlah kendaraan servis per periode dalam satu panggilan (bulanan/tahunan)")
    public ResponseEntity<BaseResponse<List<CabangComparePoint>>> trend(
            @RequestParam(value = "mode") String mode,
            @RequestParam(value = "year") Integer year,
            @RequestParam(value = "cabangId", required = false) Long cabangId) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        boolean bulanan = "bulanan".equalsIgnoreCase(mode);
        boolean tahunan = "tahunan".equalsIgnoreCase(mode);
        if (!bulanan && !tahunan) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "mode harus 'bulanan' atau 'tahunan'"));
        }

        boolean gabungan = isAllCabang(cabangId);
        Long cabangIdResolved = gabungan ? null : (cabangId != null ? cabangId : tenantResolver.currentCabangId());
        if (!gabungan && cabangIdResolved == null) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "cabangId wajib disertakan"));
        }

        List<CabangComparePoint> points = new ArrayList<>();
        if (bulanan) {
            LocalDate start = LocalDate.of(year, 1, 1);
            LocalDate end = LocalDate.of(year, 12, 1);
            List<? extends ReportBase> rows = gabungan
                    ? monthlyReportRepository.findByPerusahaanIdAndPeriodeBulanBetween(perusahaanId, start, end)
                    : monthlyReportRepository.findByPerusahaanIdAndCabangIdAndPeriodeBulanBetween(perusahaanId, cabangIdResolved, start, end);
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
            Map<String, CabangComparePoint> acc = accumulate(rows,
                    r -> YearMonth.from(((MonthlyReport) r).getPeriodeBulan()).format(fmt));
            for (int m = 1; m <= 12; m++) {
                points.add(pointOrZero(acc, YearMonth.of(year, m).format(fmt)));
            }
        } else {
            int startYear = year - 5;
            LocalDate start = LocalDate.of(startYear, 1, 1);
            LocalDate end = LocalDate.of(year, 1, 1);
            List<? extends ReportBase> rows = gabungan
                    ? yearlyReportRepository.findByPerusahaanIdAndPeriodeTahunBetween(perusahaanId, start, end)
                    : yearlyReportRepository.findByPerusahaanIdAndCabangIdAndPeriodeTahunBetween(perusahaanId, cabangIdResolved, start, end);
            Map<String, CabangComparePoint> acc = accumulate(rows,
                    r -> String.valueOf(((YearlyReport) r).getPeriodeTahun().getYear()));
            for (int y = startYear; y <= year; y++) {
                points.add(pointOrZero(acc, String.valueOf(y)));
            }
        }

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil tren laporan", points));
    }

    /** Akumulasi baris ke titik per periode (jumlahkan pendapatan & kendaraan); mendukung gabungan multi-cabang. */
    private Map<String, CabangComparePoint> accumulate(List<? extends ReportBase> rows, Function<ReportBase, String> periodeKey) {
        Map<String, CabangComparePoint> acc = new java.util.HashMap<>();
        for (ReportBase r : rows) {
            String key = periodeKey.apply(r);
            CabangComparePoint p = acc.computeIfAbsent(key, k -> new CabangComparePoint(k, BigDecimal.ZERO, 0));
            BigDecimal pendapatan = r.getPendapatanTotal() != null ? r.getPendapatanTotal() : BigDecimal.ZERO;
            int kendaraan = r.getJumlahTransaksiServis() != null ? r.getJumlahTransaksiServis() : 0;
            p.setPendapatan(p.getPendapatan().add(pendapatan));
            p.setKendaraan(p.getKendaraan() + kendaraan);
        }
        return acc;
    }

    private CabangComparePoint pointOrZero(Map<String, CabangComparePoint> acc, String periode) {
        CabangComparePoint p = acc.get(periode);
        return p != null ? p : new CabangComparePoint(periode, BigDecimal.ZERO, 0);
    }

    @GetMapping("/compare")
    @JwtRequired(permissions = {"MENU_REPORT_GRAFIK"})
    @Operation(summary = "Perbandingan antar cabang",
            description = "Time-series pendapatan & jumlah kendaraan servis per cabang untuk dibandingkan (bulanan/tahunan)")
    public ResponseEntity<BaseResponse<List<CabangCompareSeries>>> compare(
            @RequestParam(value = "mode") String mode,
            @RequestParam(value = "year") Integer year,
            @RequestParam(value = "cabangIds", required = false) String cabangIds) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        boolean bulanan = "bulanan".equalsIgnoreCase(mode);
        boolean tahunan = "tahunan".equalsIgnoreCase(mode);
        if (!bulanan && !tahunan) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Bad Request", "mode harus 'bulanan' atau 'tahunan'"));
        }

        // Cabang valid (aktif) milik perusahaan ini — sekaligus sumber namaCabang & guard lintas-tenant.
        List<Cabang> cabangAll = cabangRepository.findByPerusahaanId(perusahaanId);
        Set<Long> requested = parseCabangIds(cabangIds);
        List<Cabang> cabangTarget = cabangAll.stream()
                .filter(c -> requested.isEmpty() || requested.contains(c.getId()))
                .collect(Collectors.toList());

        List<CabangCompareSeries> result = new ArrayList<>();
        if (bulanan) {
            LocalDate start = LocalDate.of(year, 1, 1);
            LocalDate end = LocalDate.of(year, 12, 1);
            List<String> periods = new ArrayList<>();
            for (int m = 1; m <= 12; m++) {
                periods.add(YearMonth.of(year, m).format(DateTimeFormatter.ofPattern("yyyy-MM")));
            }
            for (Cabang c : cabangTarget) {
                Map<String, MonthlyReport> byPeriod = monthlyReportRepository
                        .findByPerusahaanIdAndCabangIdAndPeriodeBulanBetween(perusahaanId, c.getId(), start, end)
                        .stream()
                        .collect(Collectors.toMap(
                                r -> YearMonth.from(r.getPeriodeBulan()).format(DateTimeFormatter.ofPattern("yyyy-MM")),
                                Function.identity(), (a, b) -> a));
                List<CabangComparePoint> points = new ArrayList<>();
                for (String p : periods) {
                    points.add(toPoint(p, byPeriod.get(p)));
                }
                result.add(new CabangCompareSeries(c.getId(), c.getNamaCabang(), points));
            }
        } else {
            int startYear = year - 5;
            LocalDate start = LocalDate.of(startYear, 1, 1);
            LocalDate end = LocalDate.of(year, 1, 1);
            List<String> periods = new ArrayList<>();
            for (int y = startYear; y <= year; y++) {
                periods.add(String.valueOf(y));
            }
            for (Cabang c : cabangTarget) {
                Map<String, YearlyReport> byPeriod = yearlyReportRepository
                        .findByPerusahaanIdAndCabangIdAndPeriodeTahunBetween(perusahaanId, c.getId(), start, end)
                        .stream()
                        .collect(Collectors.toMap(
                                r -> String.valueOf(r.getPeriodeTahun().getYear()),
                                Function.identity(), (a, b) -> a));
                List<CabangComparePoint> points = new ArrayList<>();
                for (String p : periods) {
                    points.add(toPoint(p, byPeriod.get(p)));
                }
                result.add(new CabangCompareSeries(c.getId(), c.getNamaCabang(), points));
            }
        }

        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil perbandingan cabang", result));
    }

    /** Bangun satu titik; baris null → nilai 0. */
    private CabangComparePoint toPoint(String periode, ReportBase r) {
        BigDecimal pendapatan = r != null && r.getPendapatanTotal() != null ? r.getPendapatanTotal() : BigDecimal.ZERO;
        Integer kendaraan = r != null && r.getJumlahTransaksiServis() != null ? r.getJumlahTransaksiServis() : 0;
        return new CabangComparePoint(periode, pendapatan, kendaraan);
    }

    /** Parse "1,2,3" → Set<Long>; token non-numeric/0 diabaikan. Set kosong = semua cabang. */
    private Set<Long> parseCabangIds(String cabangIds) {
        Set<Long> ids = new LinkedHashSet<>();
        if (cabangIds == null || cabangIds.isBlank()) return ids;
        for (String token : cabangIds.split(",")) {
            String t = token.trim();
            if (t.isEmpty()) continue;
            try {
                long id = Long.parseLong(t);
                if (id > 0) ids.add(id);
            } catch (NumberFormatException ignored) {
                // abaikan token tak valid
            }
        }
        return ids;
    }

    // ── helpers untuk return "empty report" kalau belum ada data periode tsb ──

    private DailyReport emptyDaily(Long perusahaanId, Long cabangId, LocalDate tanggal) {
        DailyReport r = new DailyReport();
        r.setPerusahaanId(perusahaanId);
        r.setCabangId(cabangId);
        r.setTanggal(tanggal);
        return r;
    }

    private MonthlyReport emptyMonthly(Long perusahaanId, Long cabangId, LocalDate periodeBulan) {
        MonthlyReport r = new MonthlyReport();
        r.setPerusahaanId(perusahaanId);
        r.setCabangId(cabangId);
        r.setPeriodeBulan(periodeBulan);
        return r;
    }

    private YearlyReport emptyYearly(Long perusahaanId, Long cabangId, LocalDate periodeTahun) {
        YearlyReport r = new YearlyReport();
        r.setPerusahaanId(perusahaanId);
        r.setCabangId(cabangId);
        r.setPeriodeTahun(periodeTahun);
        return r;
    }
}
