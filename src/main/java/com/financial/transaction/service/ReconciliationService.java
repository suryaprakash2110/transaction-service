package com.financial.transaction.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financial.transaction.entity.Account;
import com.financial.transaction.entity.Transaction;
import com.financial.transaction.repository.AccountRepository;
import com.financial.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReconciliationService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AuditService auditService;

    @Transactional
    public Map<String, Object> reconcileDailyTransactions(LocalDate date) {
        log.info("Starting daily reconciliation for date: {}", date);
        
        Map<String, Object> reconciliationResult = new HashMap<>();
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        
        try {
            // Get all successful transactions for the day
            List<Transaction> dayTransactions = transactionRepository.findByStatusAndProcessedAtBetween(
                Transaction.TransactionStatus.SUCCESS, startOfDay, endOfDay);
            
            // Group by account and calculate expected balances
            Map<UUID, BigDecimal> expectedBalances = new HashMap<>();
            Map<UUID, BigDecimal> actualBalances = new HashMap<>();
            
            for (Transaction tx : dayTransactions) {
                // Calculate for from_account
                if (tx.getFromAccount() != null) {
                    expectedBalances.merge(tx.getFromAccount().getAccountId(), 
                        tx.getAmount().negate(), BigDecimal::add);
                }
                // Calculate for to_account
                if (tx.getToAccount() != null) {
                    expectedBalances.merge(tx.getToAccount().getAccountId(), 
                        tx.getAmount(), BigDecimal::add);
                }
            }
            
            // Get actual balances
            for (UUID accountId : expectedBalances.keySet()) {
                Account account = accountRepository.findById(accountId).orElse(null);
                if (account != null) {
                    actualBalances.put(accountId, account.getBalance());
                    // Adjust expected balance by adding the actual opening balance
                    BigDecimal openingBalance = getOpeningBalance(accountId, startOfDay);
                    expectedBalances.put(accountId, openingBalance.add(expectedBalances.get(accountId)));
                }
            }
            
            // Check for discrepancies
            List<UUID> discrepancies = findDiscrepancies(expectedBalances, actualBalances);
            
            reconciliationResult.put("date", date);
            reconciliationResult.put("totalTransactions", dayTransactions.size());
            reconciliationResult.put("totalVolume", dayTransactions.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
            reconciliationResult.put("discrepancies", discrepancies.size());
            reconciliationResult.put("discrepancyDetails", discrepancies);
            
            if (!discrepancies.isEmpty()) {
                log.warn("Found {} reconciliation discrepancies for date {}", discrepancies.size(), date);
                auditService.logEventWithoutTransaction(null, "RECONCILIATION_DISCREPANCY", 
                    "Found discrepancies for date: " + date + ", accounts: " + discrepancies);
            } else {
                log.info("Reconciliation completed successfully for date {}", date);
            }
            
        } catch (Exception e) {
            log.error("Reconciliation failed for date {}: {}", date, e.getMessage());
            reconciliationResult.put("error", e.getMessage());
        }
        
        return reconciliationResult;
    }

    private BigDecimal getOpeningBalance(UUID accountId, LocalDateTime startOfDay) {
        // Calculate opening balance by subtracting day's transactions from current balance
        BigDecimal dayNetChange = transactionRepository.getNetChangeForAccount(accountId, startOfDay, LocalDateTime.now());
        Account account = accountRepository.findById(accountId).orElse(null);
        if (account != null) {
            return account.getBalance().subtract(dayNetChange);
        }
        return BigDecimal.ZERO;
    }

    private List<UUID> findDiscrepancies(Map<UUID, BigDecimal> expected, Map<UUID, BigDecimal> actual) {
        return expected.entrySet().stream()
            .filter(entry -> {
                BigDecimal actualBalance = actual.get(entry.getKey());
                return actualBalance != null && entry.getValue().compareTo(actualBalance) != 0;
            })
            .map(Map.Entry::getKey)
            .toList();
    }
}