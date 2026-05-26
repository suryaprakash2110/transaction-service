package com.financial.transaction.service;

import com.financial.transaction.exception.DuplicateTransactionException;
import com.financial.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotencyService {

    private final TransactionRepository transactionRepository;
    private final Map<String, String> idempotencyStore = new ConcurrentHashMap<>();

    public void checkAndStoreIdempotencyKey(String idempotencyKey, String transactionId) {
        if (idempotencyStore.containsKey(idempotencyKey)) {
            if (transactionRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
                log.warn("Duplicate transaction detected for idempotency key: {}", idempotencyKey);
                throw new DuplicateTransactionException("Transaction already processed with idempotency key: " + idempotencyKey);
            }
            log.warn("Transaction with idempotency key {} is already being processed", idempotencyKey);
            throw new DuplicateTransactionException("Transaction is already being processed with idempotency key: " + idempotencyKey);
        }
        
        idempotencyStore.put(idempotencyKey, transactionId);
        log.debug("Idempotency key stored: {} for transaction: {}", idempotencyKey, transactionId);
    }

    public void releaseIdempotencyKey(String idempotencyKey) {
        idempotencyStore.remove(idempotencyKey);
        log.debug("Idempotency key released: {}", idempotencyKey);
    }
}