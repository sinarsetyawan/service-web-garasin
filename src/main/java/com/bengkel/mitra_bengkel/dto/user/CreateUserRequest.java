package com.bengkel.mitra_bengkel.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request tambah user baru")
public class CreateUserRequest {

    @NotBlank(message = "Email tidak boleh kosong")
    @Email(message = "Format email tidak valid")
    @Schema(description = "Email user", example = "kasir@bengkel.com")
    private String email;

    @NotBlank(message = "Password tidak boleh kosong")
    @Size(min = 6, message = "Password minimal 6 karakter")
    @Schema(description = "Password user (minimal 6 karakter)", example = "secret123")
    private String password;

    @NotBlank(message = "Nama tidak boleh kosong")
    @Schema(description = "Nama lengkap user", example = "Budi Santoso")
    private String nama;

    @Schema(description = "Nomor telepon", example = "081234567890")
    private String noTelepon;

    @Schema(description = "Alamat", example = "Jl. Merdeka No. 1")
    private String alamat;

    @Schema(description = "ID role", example = "2")
    private Long roleId;

    @Schema(description = "Nama role (diprioritaskan bila terisi, mis. 'Kasir'/'Gudang')", example = "Kasir")
    private String roleName;

    @Schema(description = "ID cabang (opsional)", example = "3")
    private Long cabangId;

    @Schema(description = "ID perusahaan (hanya dipakai endpoint admin; cabang endpoint mengambil dari JWT)", example = "1")
    private Long perusahaanId;

    @Schema(description = "Status user (0=nonaktif, 1=aktif)", example = "1")
    private String status;

    // ── Khusus role Mekanik ──
    @Schema(description = "Spesialisasi mekanik (hanya role Mekanik)", example = "Kaki-kaki, motor bebek")
    private String spesialisasi;

    @Schema(description = "Pengalaman mekanik (hanya role Mekanik)", example = "5 tahun di Astra Honda")
    private String pengalaman;

    @Schema(description = "Cabang penempatan mekanik (multi, hanya role Mekanik)")
    private java.util.List<Long> cabangIds;
}
