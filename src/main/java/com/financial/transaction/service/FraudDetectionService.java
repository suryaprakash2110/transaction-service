package com.financial.transaction.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.financial.transaction.entity.FraudRule;
import com.financial.transaction.entity.Transaction;
import com.financial.transaction.exception.FraudDetectionException;
import com.financial.transaction.repository.FraudRuleRepository;
import com.financial.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionService {

    private final FraudRuleRepository fraudRuleRepository;
    private final TransactionRepository transactionRepository;

    public boolean validateTransaction(Transaction transaction) {
        log.debug("Validating transaction {} against fraud rules", transaction.getTransactionId());
        
        List<FraudRule> rules = fraudRuleRepository.findEnabledRulesOrderByPriority();
        
        for (FraudRule rule : rules) {
            if (!evaluateRule(rule, transaction)) {
                log.warn("Transaction {} failed fraud rule: {}", transaction.getTransactionId(), rule.getRuleName());
                throw new FraudDetectionException("Transaction failed fraud rule: " + rule.getRuleName());
            }
        }
        
        log.debug("Transaction {} passed all fraud checks", transaction.getTransactionId());
        return true;
    }

    private boolean evaluateRule(FraudRule rule, Transaction transaction) {
        if (rule.getRuleType() == FraudRule.RuleType.AMOUNT_LIMIT) {
            return checkAmountLimit(rule, transaction.getAmount());
        } else if (rule.getRuleType() == FraudRule.RuleType.DAILY_LIMIT) {
            return checkDailyLimit(rule, transaction);
        }
        return true;
    }

    private boolean checkAmountLimit(FraudRule rule, BigDecimal amount) {
        if (rule.getMaxAmountLimit() != null && amount.compareTo(rule.getMaxAmountLimit()) > 0) {
            log.warn("Amount {} exceeds limit {}", amount, rule.getMaxAmountLimit());
            return false;
        }
        return true;
    }

    private boolean checkDailyLimit(FraudRule rule, Transaction transaction) {
        if (rule.getDailyLimit() != null && transaction.getFromAccount() != null) {
            BigDecimal dailyTotal = transactionRepository.getDailyTotalDebits(transaction.getFromAccount().getAccountId());
            BigDecimal newTotal = dailyTotal.add(transaction.getAmount());
            if (newTotal.compareTo(rule.getDailyLimit()) > 0) {
                log.warn("Daily limit exceeded: current {}, new {}, limit {}", dailyTotal, newTotal, rule.getDailyLimit());
                return false;
            }
        }
        return true;
    }
}