package com.financial.transaction.repository;

import com.financial.transaction.entity.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface FraudRuleRepository extends JpaRepository<FraudRule, UUID> {

    @Query("SELECT f FROM FraudRule f WHERE f.enabled = true ORDER BY f.priority ASC")
    List<FraudRule> findEnabledRulesOrderByPriority();
}