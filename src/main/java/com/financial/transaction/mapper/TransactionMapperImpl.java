package com.financial.transaction.mapper;

import com.financial.transaction.dto.response.TransactionResponse;
import com.financial.transaction.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapperImpl implements TransactionMapper {

    @Override
    public TransactionResponse toResponse(Transaction transaction) {
        if (transaction == null) {
            return null;
        }
        
        return TransactionResponse.builder()
            .transactionId(transaction.getTransactionId())
            .fromAccountId(transaction.getFromAccount() != null ? transaction.getFromAccount().getAccountId() : null)
            .toAccountId(transaction.getToAccount() != null ? transaction.getToAccount().getAccountId() : null)
            .amount(transaction.getAmount())
            .currency(transaction.getCurrency())
            .status(transaction.getStatus() != null ? transaction.getStatus().name() : null)
            .type(transaction.getType() != null ? transaction.getType().name() : null)
            .description(transaction.getDescription())
            .failureReason(transaction.getFailureReason())
            .processedAt(transaction.getProcessedAt())
            .createdAt(transaction.getCreatedAt())
            .build();
    }
}