package com.financial.transaction.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financial.transaction.dto.request.CreditRequest;
import com.financial.transaction.dto.request.DebitRequest;
import com.financial.transaction.dto.request.TransactionFilterRequest;
import com.financial.transaction.dto.request.TransactionRequest;
import com.financial.transaction.dto.request.TransferRequest;
import com.financial.transaction.dto.response.TransactionResponse;
import com.financial.transaction.entity.Account;
import com.financial.transaction.entity.Transaction;
import com.financial.transaction.entity.Transaction.TransactionStatus;
import com.financial.transaction.entity.Transaction.TransactionType;
import com.financial.transaction.exception.BusinessException;
import com.financial.transaction.exception.ResourceNotFoundException;
import com.financial.transaction.mapper.TransactionMapper;
import com.financial.transaction.repository.AccountRepository;
import com.financial.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final FraudDetectionService fraudDetectionService;
    private final AuditService auditService;
    private final IdempotencyService idempotencyService;
    // Remove KafkaTemplate
    // private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TransactionMapper transactionMapper;
    private final MetricsService metricsService;

    private Transaction createBaseTransaction(TransactionRequest request, TransactionType type) {
        return Transaction.builder()
            .transactionId(request.getTransactionId())
            .amount(request.getAmount())
            .currency(request.getCurrency())
            .status(TransactionStatus.INITIATED)
            .type(type)
            .description(request.getDescription())
            .idempotencyKey(request.getIdempotencyKey())
            .retryCount(0)
            .build();
    }

    @Transactional
    public TransactionResponse processDebit(DebitRequest request) {
        log.info("Processing debit transaction: {}", request.getTransactionId());
        
        idempotencyService.checkAndStoreIdempotencyKey(request.getIdempotencyKey(), 
            request.getTransactionId().toString());
        
        try {
            Account account = accountRepository.findById(request.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + request.getAccountId()));
            
            if (!account.isActive()) {
                throw new BusinessException("Account is not active");
            }
            
            Transaction transaction = createBaseTransaction(request, TransactionType.DEBIT);
            transaction.setFromAccount(account);
            
            transaction = transactionRepository.save(transaction);
            auditService.logEvent(transaction, "TRANSACTION_INITIATED", "Debit transaction initiated");
            
            if (!fraudDetectionService.validateTransaction(transaction)) {
                transaction.markFailed("Fraud detection failed");
                transactionRepository.save(transaction);
                auditService.logEvent(transaction, "TRANSACTION_FAILED", "Failed fraud detection");
                idempotencyService.releaseIdempotencyKey(request.getIdempotencyKey());
                throw new BusinessException("Transaction failed fraud detection");
            }
            
            transaction.setStatus(TransactionStatus.PROCESSING);
            transactionRepository.save(transaction);
            
            accountService.updateBalance(account.getAccountId(), request.getAmount().negate(), 
                transaction.getTransactionId());
            
            transaction.markSuccess();
            transactionRepository.save(transaction);
            
            auditService.logEvent(transaction, "TRANSACTION_SUCCESS", 
                "Debit processed successfully. Amount: " + request.getAmount());
            
            // Remove Kafka send
            // kafkaTemplate.send("transaction-events", transaction);
            metricsService.recordTransaction(transaction);
            
            log.info("Debit transaction completed successfully: {}", request.getTransactionId());
            return transactionMapper.toResponse(transaction);
            
        } catch (Exception e) {
            log.error("Debit transaction failed: {}", e.getMessage());
            idempotencyService.releaseIdempotencyKey(request.getIdempotencyKey());
            throw e;
        }
    }

    @Transactional
    public TransactionResponse processCredit(CreditRequest request) {
        log.info("Processing credit transaction: {}", request.getTransactionId());
        
        idempotencyService.checkAndStoreIdempotencyKey(request.getIdempotencyKey(), 
            request.getTransactionId().toString());
        
        try {
            Account account = accountRepository.findById(request.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + request.getAccountId()));
            
            if (!account.isActive()) {
                throw new BusinessException("Account is not active");
            }
            
            Transaction transaction = createBaseTransaction(request, TransactionType.CREDIT);
            transaction.setToAccount(account);
            
            transaction = transactionRepository.save(transaction);
            auditService.logEvent(transaction, "TRANSACTION_INITIATED", "Credit transaction initiated");
            
            if (!fraudDetectionService.validateTransaction(transaction)) {
                transaction.markFailed("Fraud detection failed");
                transactionRepository.save(transaction);
                auditService.logEvent(transaction, "TRANSACTION_FAILED", "Failed fraud detection");
                idempotencyService.releaseIdempotencyKey(request.getIdempotencyKey());
                throw new BusinessException("Transaction failed fraud detection");
            }
            
            transaction.setStatus(TransactionStatus.PROCESSING);
            transactionRepository.save(transaction);
            
            accountService.updateBalance(account.getAccountId(), request.getAmount(), 
                transaction.getTransactionId());
            
            transaction.markSuccess();
            transactionRepository.save(transaction);
            
            auditService.logEvent(transaction, "TRANSACTION_SUCCESS", 
                "Credit processed successfully. Amount: " + request.getAmount());
            
            // Remove Kafka send
            // kafkaTemplate.send("transaction-events", transaction);
            metricsService.recordTransaction(transaction);
            
            log.info("Credit transaction completed successfully: {}", request.getTransactionId());
            return transactionMapper.toResponse(transaction);
            
        } catch (Exception e) {
            log.error("Credit transaction failed: {}", e.getMessage());
            idempotencyService.releaseIdempotencyKey(request.getIdempotencyKey());
            throw e;
        }
    }

    @Retryable(
        value = {Exception.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @Transactional
    public TransactionResponse processTransfer(TransferRequest request) {
        log.info("Processing transfer transaction: {}", request.getTransactionId());
        
        if (request.getFromAccountId().equals(request.getToAccountId())) {
            throw new BusinessException("Cannot transfer to the same account");
        }
        
        idempotencyService.checkAndStoreIdempotencyKey(request.getIdempotencyKey(), 
            request.getTransactionId().toString());
        
        try {
            Account fromAccount = accountRepository.findByIdWithPessimisticLock(request.getFromAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("From account not found: " + request.getFromAccountId()));
            
            Account toAccount = accountRepository.findById(request.getToAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("To account not found: " + request.getToAccountId()));
            
            if (!fromAccount.isActive() || !toAccount.isActive()) {
                throw new BusinessException("One or both accounts are not active");
            }
            
            if (!fromAccount.hasSufficientBalance(request.getAmount())) {
                throw new BusinessException("Insufficient balance in source account. Available: " + 
                    fromAccount.getBalance());
            }
            
            Transaction transaction = createBaseTransaction(request, TransactionType.TRANSFER);
            transaction.setFromAccount(fromAccount);
            transaction.setToAccount(toAccount);
            
            transaction = transactionRepository.save(transaction);
            auditService.logEvent(transaction, "TRANSACTION_INITIATED", 
                String.format("Transfer initiated from %s to %s", request.getFromAccountId(), request.getToAccountId()));
            
            if (!fraudDetectionService.validateTransaction(transaction)) {
                transaction.markFailed("Fraud detection failed");
                transactionRepository.save(transaction);
                auditService.logEvent(transaction, "TRANSACTION_FAILED", "Failed fraud detection");
                idempotencyService.releaseIdempotencyKey(request.getIdempotencyKey());
                throw new BusinessException("Transaction failed fraud detection");
            }
            
            transaction.setStatus(TransactionStatus.PROCESSING);
            transactionRepository.save(transaction);
            
            accountService.updateBalance(fromAccount.getAccountId(), request.getAmount().negate(), 
                transaction.getTransactionId());
            accountService.updateBalance(toAccount.getAccountId(), request.getAmount(), 
                transaction.getTransactionId());
            
            transaction.markSuccess();
            transactionRepository.save(transaction);
            
            auditService.logEvent(transaction, "TRANSACTION_SUCCESS", 
                String.format("Transfer completed: %s %s transferred", request.getAmount(), request.getCurrency()));
            
            // Remove Kafka send
            // kafkaTemplate.send("transaction-events", transaction);
            metricsService.recordTransaction(transaction);
            
            log.info("Transfer transaction completed successfully: {}", request.getTransactionId());
            return transactionMapper.toResponse(transaction);
            
        } catch (Exception e) {
            log.error("Transfer transaction failed: {}", e.getMessage());
            idempotencyService.releaseIdempotencyKey(request.getIdempotencyKey());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(UUID transactionId) {
        log.debug("Fetching transaction: {}", transactionId);
        
        Transaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionId));
        
        return transactionMapper.toResponse(transaction);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionHistory(TransactionFilterRequest filter) {
        log.debug("Fetching transaction history with filters");
        
        Sort.Direction direction = Sort.Direction.fromString(
            filter.getSortDirection() != null ? filter.getSortDirection() : "DESC"
        );
        
        Pageable pageable = PageRequest.of(
            filter.getPage(), 
            filter.getSize(), 
            Sort.by(direction, filter.getSortBy() != null ? filter.getSortBy() : "createdAt")
        );
        
        Page<Transaction> transactions = transactionRepository.searchTransactions(
            filter.getFromAccountId(),
            filter.getToAccountId(),
            filter.getStatus(),
            filter.getType(),
            filter.getStartDate(),
            filter.getEndDate(),
            pageable
        );
        
        return transactions.map(transactionMapper::toResponse);
    }
}