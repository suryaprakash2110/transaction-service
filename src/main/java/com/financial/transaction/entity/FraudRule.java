package com.financial.transaction.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "fraud_rule")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class FraudRule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "rule_id")
    private UUID ruleId;

    @Column(name = "rule_name", unique = true, nullable = false)
    private String ruleName;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    private RuleType ruleType;

    @Column(name = "max_amount_limit")
    private BigDecimal maxAmountLimit;

    @Column(name = "daily_limit")
    private BigDecimal dailyLimit;

    @Column(name = "enabled")
    private Boolean enabled;

    @Column(name = "priority")
    private Integer priority;

    public enum RuleType {
        AMOUNT_LIMIT, DAILY_LIMIT, VELOCITY_CHECK
    }
}