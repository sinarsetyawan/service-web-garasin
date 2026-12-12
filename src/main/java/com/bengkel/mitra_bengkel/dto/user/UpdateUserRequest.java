package com.bengkel.mitra_bengkel.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO untuk request update data user")
public class UpdateUserRequest {

    @Schema(description = "Nama lengkap user", example = "Budi Santoso")
    private String nama;

    @Schema(description = "Nomor telepon", example = "081234567890")
    private String noTelepon;

    @Schema(description = "Alamat", example = "Jl. Merdeka No. 1")
    private String alamat;

    @Schema(description = "Status user (0=nonaktif, 1=aktif)", example = "1")
    private String status;

    @Schema(description = "ID role baru", example = "2")
    private Long roleId;

    @Schema(description = "Nama role baru (diprioritaskan bila terisi, mis. 'Kasir'/'Gudang')", example = "Kasir")
    private String roleName;

    @Schema(description = "ID cabang baru (null untuk hapus cabang)", example = "3")
    private Long cabangId;

    @Schema(description = "Password lama (wajib saat user mengganti password sendiri)", example = "OldSecret123")
    private String currentPassword;

    @Size(min = 10, max = 15, message = "Password baru harus 10–15 karakter")
    @Schema(description = "Password baru (opsional, isi jika ingin mengubah password). 10–15 karakter, wajib huruf besar, huruf kecil, dan angka.", example = "NewSecret123")
    private String newPassword;

    // ── Khusus role Mekanik ──
    @Schema(description = "Spesialisasi mekanik (hanya role Mekanik)", example = "Kaki-kaki, motor bebek")
    private String spesialisasi;

    @Schema(description = "Pengalaman mekanik (hanya role Mekanik)", example = "5 tahun di Astra Honda")
    private String pengalaman;

    @Schema(description = "Cabang penempatan mekanik (multi, hanya role Mekanik)")
    private java.util.List<Long> cabangIds;
}
