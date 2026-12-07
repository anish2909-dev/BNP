package com.bnp.trs.transaction;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionIntakeService {
  private static final Logger log = LoggerFactory.getLogger(TransactionIntakeService.class);
  private final TransactionRepository repository;

  public TransactionIntakeService(TransactionRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public TransactionEntity accept(TransactionDtos.CreateRequest request) {
    if (repository.findByTransactionRef(request.transactionRef()).isPresent()) {
      log.warn("Rejected duplicate transaction reference");
      throw new IllegalStateException("transactionRef already exists: " + request.transactionRef());
    }
    TransactionEntity transaction =
        repository.save(
            new TransactionEntity(
                request.transactionRef(),
                request.customerId(),
                request.amount(),
                request.currency()));
    log.info("Accepted transaction {}", transaction.getId());
    return transaction;
  }

  @Transactional(readOnly = true)
  public TransactionEntity get(UUID id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + id));
  }
}
