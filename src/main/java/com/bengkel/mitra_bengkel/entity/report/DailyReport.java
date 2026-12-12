package com.bengkel.mitra_bengkel.entity.report;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "daily_report", uniqueConstraints = {
        @UniqueConstraint(name = "uk_daily_report_scope", columnNames = {"perusahaan_id", "cabang_id", "tanggal"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class DailyReport extends ReportBase {

    @Column(name = "tanggal", nullable = false)
    private LocalDate tanggal;
}
