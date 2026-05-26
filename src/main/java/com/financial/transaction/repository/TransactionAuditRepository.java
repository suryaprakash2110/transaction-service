package com.financial.transaction.repository;

import com.financial.transaction.entity.TransactionAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransactionAuditRepository extends JpaRepository<TransactionAudit, UUID> {
}