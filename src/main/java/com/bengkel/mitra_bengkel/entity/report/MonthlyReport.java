package com.bengkel.mitra_bengkel.entity.report;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "monthly_report", uniqueConstraints = {
        @UniqueConstraint(name = "uk_monthly_report_scope", columnNames = {"perusahaan_id", "cabang_id", "periode_bulan"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class MonthlyReport extends ReportBase {

    @Column(name = "periode_bulan", nullable = false)
    private LocalDate periodeBulan;
}
