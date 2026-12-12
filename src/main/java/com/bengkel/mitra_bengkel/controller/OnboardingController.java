package com.bengkel.mitra_bengkel.controller;

import com.bengkel.mitra_bengkel.dto.layanan.CreateLayananRequest;
import com.bengkel.mitra_bengkel.dto.mekanik.CreateMekanikRequest;
import com.bengkel.mitra_bengkel.dto.onboarding.OnboardingCabangRequest;
import com.bengkel.mitra_bengkel.dto.onboarding.OnboardingProfilRequest;
import com.bengkel.mitra_bengkel.dto.onboarding.OnboardingStatusResponse;
import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import com.bengkel.mitra_bengkel.dto.user.CreateUserRequest;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.service.EmailVerificationService;
import com.bengkel.mitra_bengkel.service.OnboardingService;
import com.bengkel.mitra_bengkel.util.JwtContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/onboarding")
@RequiredArgsConstructor
@Tag(name = "Onboarding API", description = "API untuk proses onboarding bengkel baru")
public class OnboardingController {

    private final OnboardingService onboardingService;
    private final EmailVerificationService emailVerificationService;

    @GetMapping("/status")
    @Operation(summary = "Status onboarding", description = "Mengambil status onboarding dan data perusahaan/cabang saat ini")
    public ResponseEntity<BaseResponse<OnboardingStatusResponse>> getStatus() {
        Long userId = requireUserId();
        OnboardingStatusResponse status = onboardingService.getStatus(userId);
        return ResponseEntity.ok(BaseResponse.success("Status onboarding", status));
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Step 1 — Kirim ulang link verifikasi email")
    public ResponseEntity<BaseResponse<Void>> resendVerification() {
        Long userId = requireUserId();
        emailVerificationService.requestVerification(userId);
        return ResponseEntity.ok(BaseResponse.success("Link verifikasi telah dikirim ulang ke email Anda", null));
    }

    @PutMapping("/profil")
    @Operation(summary = "Step 2 — Simpan profil perusahaan")
    public ResponseEntity<BaseResponse<Void>> saveProfil(@Valid @RequestBody OnboardingProfilRequest request) {
        Long userId = requireUserId();
        onboardingService.saveProfil(userId, request);
        return ResponseEntity.ok(BaseResponse.success("Profil perusahaan berhasil disimpan", null));
    }

    @PutMapping("/cabang")
    @Operation(summary = "Step 3 — Simpan data cabang utama")
    public ResponseEntity<BaseResponse<Void>> saveCabang(@Valid @RequestBody OnboardingCabangRequest request) {
        Long userId = requireUserId();
        onboardingService.saveCabang(userId, request);
        return ResponseEntity.ok(BaseResponse.success("Data cabang berhasil disimpan", null));
    }

    @PostMapping("/user")
    @Operation(summary = "Step 4a — Tambah user/staff (opsional)")
    public ResponseEntity<BaseResponse<Void>> addUser(@Valid @RequestBody CreateUserRequest request) {
        Long userId = requireUserId();
        onboardingService.addUser(userId, request);
        return ResponseEntity.ok(BaseResponse.success("User berhasil ditambahkan", null));
    }

    @PostMapping("/mekanik")
    @Operation(summary = "Step 4b — Tambah mekanik (opsional)")
    public ResponseEntity<BaseResponse<Void>> addMekanik(@Valid @RequestBody CreateMekanikRequest request) {
        Long userId = requireUserId();
        onboardingService.addMekanik(userId, request);
        return ResponseEntity.ok(BaseResponse.success("Mekanik berhasil ditambahkan", null));
    }

    @PostMapping("/layanan")
    @Operation(summary = "Step 5 — Tambah layanan (opsional)")
    public ResponseEntity<BaseResponse<Void>> addLayanan(@Valid @RequestBody CreateLayananRequest request) {
        Long userId = requireUserId();
        onboardingService.addLayanan(userId, request);
        return ResponseEntity.ok(BaseResponse.success("Layanan berhasil ditambahkan", null));
    }

    @PostMapping("/complete")
    @Operation(summary = "Step 6 — Tandai onboarding selesai")
    public ResponseEntity<BaseResponse<Void>> complete() {
        Long userId = requireUserId();
        onboardingService.complete(userId);
        return ResponseEntity.ok(BaseResponse.success("Onboarding selesai. Selamat datang!", null));
    }

    private Long requireUserId() {
        Long userId = JwtContext.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("User tidak terautentikasi");
        }
        return userId;
    }
}
