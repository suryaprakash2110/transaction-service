package com.financial.transaction.mapper;

import com.financial.transaction.dto.response.TransactionResponse;
import com.financial.transaction.entity.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface TransactionMapper {

    TransactionMapper INSTANCE = Mappers.getMapper(TransactionMapper.class);

    @Mapping(target = "fromAccountId", source = "fromAccount.accountId")
    @Mapping(target = "toAccountId", source = "toAccount.accountId")
    TransactionResponse toResponse(Transaction transaction);
}