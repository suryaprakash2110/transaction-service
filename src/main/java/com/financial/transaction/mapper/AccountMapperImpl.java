package com.financial.transaction.mapper;

import com.financial.transaction.dto.request.CreateAccountRequest;
import com.financial.transaction.dto.response.AccountResponse;
import com.financial.transaction.entity.Account;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class AccountMapperImpl implements AccountMapper {

    @Override
    public Account toEntity(CreateAccountRequest request) {
        if (request == null) {
            return null;
        }
        
        Account account = new Account();
        account.setAccountHolderName(request.getAccountHolderName());
        account.setAccountNumber(request.getAccountNumber());
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(Account.AccountStatus.ACTIVE);
        
        return account;
    }

    @Override
    public AccountResponse toResponse(Account account) {
        if (account == null) {
            return null;
        }
        
        return AccountResponse.builder()
            .accountId(account.getAccountId())
            .accountHolderName(account.getAccountHolderName())
            .accountNumber(account.getAccountNumber())
            .balance(account.getBalance())
            .status(account.getStatus() != null ? account.getStatus().name() : null)
            .createdAt(account.getCreatedAt())
            .updatedAt(account.getUpdatedAt())
            .build();
    }
}