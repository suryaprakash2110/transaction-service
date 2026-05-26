package com.financial.transaction.repository;

import com.financial.transaction.entity.Transaction;
import com.financial.transaction.entity.Transaction.TransactionStatus;
import com.financial.transaction.entity.Transaction.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    @Query("SELECT t FROM Transaction t WHERE " +
           "(:fromAccountId IS NULL OR t.fromAccount.accountId = :fromAccountId) AND " +
           "(:toAccountId IS NULL OR t.toAccount.accountId = :toAccountId) AND " +
           "(:status IS NULL OR t.status = :status) AND " +
           "(:type IS NULL OR t.type = :type) AND " +
           "(:startDate IS NULL OR t.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR t.createdAt <= :endDate)")
    Page<Transaction> searchTransactions(@Param("fromAccountId") UUID fromAccountId,
                                         @Param("toAccountId") UUID toAccountId,
                                         @Param("status") TransactionStatus status,
                                         @Param("type") TransactionType type,
                                         @Param("startDate") LocalDateTime startDate,
                                         @Param("endDate") LocalDateTime endDate,
                                         Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.fromAccount.accountId = :accountId " +
           "AND t.status = 'SUCCESS' " +
           "AND DATE(t.createdAt) = CURRENT_DATE")
    BigDecimal getDailyTotalDebits(@Param("accountId") UUID accountId);

    @Query("SELECT t FROM Transaction t WHERE t.status = :status AND t.processedAt BETWEEN :start AND :end")
    List<Transaction> findByStatusAndProcessedAtBetween(@Param("status") TransactionStatus status,
                                                        @Param("start") LocalDateTime start,
                                                        @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(SUM(CASE WHEN t.fromAccount.accountId = :accountId THEN -t.amount ELSE t.amount END), 0) " +
           "FROM Transaction t WHERE (t.fromAccount.accountId = :accountId OR t.toAccount.accountId = :accountId) " +
           "AND t.status = 'SUCCESS' AND t.createdAt BETWEEN :start AND :end")
    BigDecimal getNetChangeForAccount(@Param("accountId") UUID accountId,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);
}