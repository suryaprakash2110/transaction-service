package com.financial.transaction.service;

import com.financial.transaction.dto.request.CreateAccountRequest;
import com.financial.transaction.dto.response.AccountResponse;
import com.financial.transaction.entity.Account;
import com.financial.transaction.exception.BusinessException;
import com.financial.transaction.exception.ResourceNotFoundException;
import com.financial.transaction.mapper.AccountMapper;
import com.financial.transaction.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    @SuppressWarnings("unused")
	private final AuditService auditService;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        log.info("Creating account for holder: {}", request.getAccountHolderName());
        
        if (accountRepository.existsByAccountNumber(request.getAccountNumber())) {
            throw new BusinessException("Account number already exists: " + request.getAccountNumber());
        }
        
        Account account = Account.builder()
            .accountHolderName(request.getAccountHolderName())
            .accountNumber(request.getAccountNumber())
            .balance(BigDecimal.ZERO)
            .status(Account.AccountStatus.ACTIVE)
            .build();
        
        Account savedAccount = accountRepository.save(account);
        
        log.info("Account created successfully with ID: {}", savedAccount.getAccountId());
        return accountMapper.toResponse(savedAccount);
    }

    @Cacheable(value = "accounts", key = "#accountId")
    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID accountId) {
        log.debug("Fetching account with ID: {}", accountId);
        
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found with ID: " + accountId));
        
        return accountMapper.toResponse(account);
    }

    @Transactional
    public void updateBalance(UUID accountId, BigDecimal amount, UUID transactionId) {
        log.debug("Updating balance for account {} by {} (transaction: {})", accountId, amount, transactionId);
        
        Account account = accountRepository.findByIdWithOptimisticLock(accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));
        
        if (!account.isActive()) {
            throw new BusinessException("Account is not active: " + accountId);
        }
        
        if (amount.compareTo(BigDecimal.ZERO) < 0 && !account.hasSufficientBalance(amount.negate())) {
            throw new BusinessException("Insufficient balance. Current balance: " + account.getBalance());
        }
        
        BigDecimal oldBalance = account.getBalance();
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);
        
        log.debug("Balance updated for account {}: {} -> {}", accountId, oldBalance, account.getBalance());
        evictAccountCache(accountId);
    }

    @CacheEvict(value = "accounts", key = "#accountId")
    public void evictAccountCache(UUID accountId) {
        log.debug("Evicted account from cache: {}", accountId);
    }
}