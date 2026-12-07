package com.bnp.trs.transaction;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<TransactionEntity, UUID> {
  Optional<TransactionEntity> findByTransactionRef(String transactionRef);
}
