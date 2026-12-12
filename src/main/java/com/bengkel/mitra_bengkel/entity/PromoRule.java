package com.bengkel.mitra_bengkel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "promo_rule")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromoRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promo_id", nullable = false)
    private Promo promo;

    @Column(name = "rule_type", length = 50, nullable = false)
    private String ruleType;

    @Column(name = "operator", length = 20)
    private String operator;

    @Column(name = "rule_value", length = 255)
    private String ruleValue;
}
