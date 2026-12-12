package com.bengkel.mitra_bengkel.entity.report;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "yearly_report", uniqueConstraints = {
        @UniqueConstraint(name = "uk_yearly_report_scope", columnNames = {"perusahaan_id", "cabang_id", "periode_tahun"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class YearlyReport extends ReportBase {

    @Column(name = "periode_tahun", nullable = false)
    private LocalDate periodeTahun;
}
