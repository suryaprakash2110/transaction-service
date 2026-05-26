package com.financial.transaction.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class MetricsResponse {
    private long totalTransactions;
    private long successfulTransactions;
    private long failedTransactions;
    private BigDecimal totalVolume;
    private double averageResponseTime;
    private Map<String, Long> transactionsByType;
    private Map<String, Long> transactionsByStatus;
}