package com.bnp.trs.audit;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
  private final AuditRepository repository;

  public AuditService(AuditRepository repository) {
    this.repository = repository;
  }

  public void record(UUID tx, String action, String actor, String remarks) {
    repository.save(new AuditEntity(tx, action, actor, remarks));
  }

  @Transactional(readOnly = true)
  public List<AuditEntity> history(UUID tx) {
    return repository.findByTransactionIdOrderByCreatedAtAsc(tx);
  }
}
