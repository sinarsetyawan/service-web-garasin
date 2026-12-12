package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "promo_benefit")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromoBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promo_id", nullable = false)
    private Promo promo;

    @Column(name = "benefit_type", length = 50, nullable = false)
    private String benefitType;

    @Column(name = "benefit_value", precision = 18, scale = 2)
    private BigDecimal benefitValue;

    @Column(name = "target_type", length = 50)
    private String targetType;

    @Column(name = "target_id")
    private Long targetId;
}
