package com.financial.transaction.scheduler;

import com.financial.transaction.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReconciliationScheduler {

    private final ReconciliationService reconciliationService;

    @Scheduled(cron = "0 0 1 * * ?") // Run at 1 AM daily
    public void dailyReconciliation() {
        log.info("Starting scheduled daily reconciliation");
        LocalDate yesterday = LocalDate.now().minusDays(1);
        
        try {
            var result = reconciliationService.reconcileDailyTransactions(yesterday);
            log.info("Daily reconciliation completed for {}: {}", yesterday, result);
        } catch (Exception e) {
            log.error("Daily reconciliation failed for {}: {}", yesterday, e.getMessage());
        }
    }

    @Scheduled(fixedDelay = 60000) // Run every minute
    public void retryFailedTransactions() {
        log.debug("Checking for failed transactions to retry");
        // Implementation for retrying failed transactions can be added here
    }
}