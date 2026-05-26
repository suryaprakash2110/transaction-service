package com.financial.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.transaction.entity.Transaction;
import com.financial.transaction.entity.TransactionAudit;
import com.financial.transaction.repository.TransactionAuditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final TransactionAuditRepository auditRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Async
    public void logEvent(Transaction transaction, String eventType, String message) {
        logEvent(transaction, eventType, message, null);
    }

    @Async
    public void logEvent(Transaction transaction, String eventType, String message, Map<String, Object> additionalMetadata) {
        try {
            Map<String, Object> metadata = new HashMap<>();
            if (additionalMetadata != null) {
                metadata.putAll(additionalMetadata);
            }
            metadata.put("timestamp", System.currentTimeMillis());
            
            String metadataJson = objectMapper.writeValueAsString(metadata);
            
            TransactionAudit audit = TransactionAudit.builder()
                .transaction(transaction)
                .eventType(eventType)
                .message(message)
                .metadata(metadataJson)
                .build();
            
            auditRepository.save(audit);
            log.debug("Audit log saved - Transaction: {}, Event: {}", 
                      transaction.getTransactionId(), eventType);
        } catch (Exception e) {
            log.error("Failed to save audit log for transaction {}: {}", 
                      transaction.getTransactionId(), e.getMessage());
        }
    }

    @Async
    public void logEventWithoutTransaction(UUID transactionId, String eventType, String message) {
        try {
            TransactionAudit audit = TransactionAudit.builder()
                .eventType(eventType)
                .message(message)
                .metadata("{\"transactionId\": \"" + transactionId + "\"}")
                .build();
            
            auditRepository.save(audit);
            log.debug("Audit log saved - Transaction: {}, Event: {}", transactionId, eventType);
        } catch (Exception e) {
            log.error("Failed to save audit log for transaction {}: {}", transactionId, e.getMessage());
        }
    }
}