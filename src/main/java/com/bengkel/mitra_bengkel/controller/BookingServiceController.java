package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.annotation.JwtRequired;
import com.bengkel.mitra_bengkel.dto.booking.BookingDailySummaryResponse;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.booking.CreateBookingServiceRequest;
import com.bengkel.mitra_bengkel.dto.booking.BookingServiceResponse;
import com.bengkel.mitra_bengkel.dto.booking.BookingLookupResponse;
import com.bengkel.mitra_bengkel.dto.booking.CheckinRequest;
import com.bengkel.mitra_bengkel.dto.booking.UpdateBookingServiceRequest;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.service.BookingServiceService;
import com.bengkel.mitra_bengkel.util.TenantResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/booking-service")
@RequiredArgsConstructor
@Tag(name = "Booking Service API", description = "API untuk mengelola data booking service bengkel")
public class BookingServiceController {

    private static final Logger log = LoggerFactory.getLogger(BookingServiceController.class);
    private final BookingServiceService bookingServiceService;
    private final TenantResolver tenantResolver;

    @GetMapping
    @JwtRequired(permissions = {"MENU_BOOKING", "MENU_ANTRIAN"})
    @Operation(summary = "Mengambil semua data booking dengan pagination", description = "Endpoint untuk mengambil semua data booking dari database dengan pagination")
    public ResponseEntity<BaseResponse<PaginationResponse<BookingServiceResponse>>> getAllBooking(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPage", defaultValue = "10") int perPage,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info(
                "Request getAllBookings - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}, perusahaanId: {}",
                page, perPage, search, status, startDate, endDate, perusahaanId);
        PaginationResponse<BookingServiceResponse> paginationResponse = bookingServiceService
                .getAllBookingsWithPagination(
                        page, perPage, search, status, startDate, endDate, perusahaanId);
        log.info("Response getAllBookings: {} data ditemukan", paginationResponse.getData().size());
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data booking", paginationResponse));
    }

    @GetMapping("/daily-summary")
    @JwtRequired(permissions = {"MENU_BOOKING", "MENU_ANTRIAN"})
    @Operation(summary = "Ringkasan booking per hari per channel",
               description = "Mengambil jumlah booking per tanggal dikelompokkan per channel (ONLINE/WALK_IN/FRONTDESK) untuk kalender")
    public ResponseEntity<BaseResponse<List<BookingDailySummaryResponse>>> getDailySummary(
            @Parameter(description = "Bulan dalam format YYYY-MM", required = true) @RequestParam("month") String month) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request getDailySummary - month: {}, perusahaanId: {}", month, perusahaanId);
        List<BookingDailySummaryResponse> response = bookingServiceService.getDailySummary(month, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil ringkasan booking harian", response));
    }

    @GetMapping("/lookup-by-kode")
    @JwtRequired(permissions = {"MENU_TRANSAKSI", "MENU_BOOKING"})
    @Operation(summary = "Lookup booking by kode untuk auto-fill transaksi")
    public ResponseEntity<BaseResponse<BookingLookupResponse>> lookupByKode(
            @RequestParam("kode") String kode) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();
        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long cabangId = tenantResolver.currentCabangId();
        log.info("Request lookupByKode - kode: {}, cabangId: {}", kode, cabangId);
        BookingLookupResponse response = bookingServiceService.lookupByKode(kode, cabangId, perusahaanId);
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengambil data booking", response));
    }

    @PostMapping
    @JwtRequired(permissions = {"BOOKING_CREATE"})
    @Operation(summary = "Menambah booking baru", description = "Endpoint untuk menambah booking baru ke database")
    public ResponseEntity<BaseResponse<BookingServiceResponse>> createBooking(
            @Parameter(description = "Data booking baru", required = true) @Valid @RequestBody CreateBookingServiceRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request createBooking payload: {}", request);
        BookingServiceResponse response = bookingServiceService.saveBooking(request, perusahaanId);
        log.info("Response createBooking: Booking berhasil dibuat");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success("Berhasil menambah booking baru", response));
    }

    @PostMapping("/update-booking")
    @JwtRequired(permissions = {"BOOKING_UPDATE"})
    @Operation(summary = "Mengupdate booking", description = "Endpoint untuk mengupdate data booking berdasarkan ID")
    public ResponseEntity<BaseResponse<BookingServiceResponse>> updateBooking(
            @Parameter(description = "Data booking yang akan diupdate", required = true) @Valid @RequestBody UpdateBookingServiceRequest request) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        Long id = request.getId();
        log.info("Request updateBooking - id: {}, payload: {}", id, request);
        BookingServiceResponse response = bookingServiceService.updateBooking(id, request, perusahaanId);
        log.info("Response updateBooking: Booking berhasil diupdate");
        return ResponseEntity.ok(BaseResponse.success("Berhasil mengupdate booking", response));
    }

    @PostMapping("/{id}/checkin")
    @JwtRequired(permissions = {"BOOKING_CREATE"})
    @Operation(summary = "Check-in booking", description = "Endpoint untuk check-in booking yang sudah dibuat — membuat antrian baru dan mengubah status booking ke CHECKIN")
    public ResponseEntity<BaseResponse<BookingServiceResponse>> checkinBooking(
            @Parameter(description = "ID Booking", required = true) @PathVariable("id") Long id,
            @RequestBody(required = false) CheckinRequest body) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request checkinBooking - id: {}, perusahaanId: {}", id, perusahaanId);
        BookingServiceResponse response = bookingServiceService.checkinBooking(
                id, perusahaanId,
                body != null ? body.getLatitude() : null,
                body != null ? body.getLongitude() : null);
        log.info("Response checkinBooking: Booking ID {} berhasil check-in", id);
        return ResponseEntity.ok(BaseResponse.success("Berhasil check-in booking", response));
    }

    @DeleteMapping("/{id}")
    @JwtRequired(permissions = {"BOOKING_DELETE"})
    @Operation(summary = "Menghapus booking", description = "Endpoint untuk menghapus booking berdasarkan ID")
    public ResponseEntity<BaseResponse<Void>> deleteBooking(
            @Parameter(description = "ID Booking", required = true) @PathVariable("id") Long id) {

        Long perusahaanId = tenantResolver.currentPerusahaanId();

        if (perusahaanId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(BaseResponse.error("Unauthorized", "User tidak memiliki perusahaan"));
        }

        log.info("Request deleteBooking - id: {}, perusahaanId: {}", id, perusahaanId);
        Boolean deleted = bookingServiceService.deleteBooking(id, perusahaanId);
        if (deleted) {
            log.info("Response deleteBooking: berhasil membatalkan booking");
            return ResponseEntity.ok(BaseResponse.success("Berhasil batalkan booking", null));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(BaseResponse.error("Not Found", "Booking tidak ditemukan"));
        }
    }
}
