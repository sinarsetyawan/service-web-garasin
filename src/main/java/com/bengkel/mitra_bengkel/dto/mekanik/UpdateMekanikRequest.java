package com.bengkel.mitra_bengkel.dto.mekanik;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMekanikRequest {
    @NotNull(message = "ID mekanik tidak boleh kosong")
    private Long id;

    @NotBlank(message = "Nama mekanik tidak boleh kosong")
    private String nama;
    private String noHp;
    private String email;
    private String spesialisasi;
    private String pengalaman;
    private String alamat;
    private String status;
    /** Cabang tempat mekanik ditempatkan (membership). */
    private List<Long> cabangIds;
}
