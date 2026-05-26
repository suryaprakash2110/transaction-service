package com.financial.transaction.service;

import java.math.BigDecimal;
import java.util.HashMap;

import org.springframework.stereotype.Service;

import com.financial.transaction.dto.response.MetricsResponse;
import com.financial.transaction.entity.Transaction;
import com.financial.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetricsService {

    @SuppressWarnings("unused")
	private final TransactionRepository transactionRepository;

    public void recordTransaction(Transaction transaction) {
        log.debug("Metrics recorded for transaction: {}", transaction.getTransactionId());
    }

    public MetricsResponse getTransactionMetrics() {
        return MetricsResponse.builder()
            .totalTransactions(0)
            .successfulTransactions(0)
            .failedTransactions(0)
            .totalVolume(BigDecimal.ZERO)
            .averageResponseTime(0.0)
            .transactionsByType(new HashMap<>())
            .transactionsByStatus(new HashMap<>())
            .build();
    }
}