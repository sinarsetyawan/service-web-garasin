package com.bengkel.mitra_bengkel.dto.antrian;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueInfoResponse {

    private Long id;
    private String nomorAntrian;
    private String statusAntrian;
    private LocalDateTime tanggalAntrian;

    private Long pelangganId;
    private String namaPelanggan;
    private String noHpPelanggan;

    private Long cabangId;
    private String namaCabang;

    /** Antrian yang sedang dilayani saat ini (CALLING / ON_PROGRESS) — bisa null */
    private CurrentServing currentServing;

    /** Jumlah orang yang masih harus dilayani sebelum giliran ini (status WAITING/CALLING/ON_PROGRESS) */
    private Long peopleAhead;

    /** Total antrian aktif hari ini (belum DONE/SKIPPED/CANCEL) */
    private Long totalActiveToday;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CurrentServing {
        private Long id;
        private String nomorAntrian;
        private String statusAntrian;
        private String namaPelanggan;
        private Integer nomorLoket;
    }
}
