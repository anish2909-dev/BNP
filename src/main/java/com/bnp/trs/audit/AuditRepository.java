package com.bnp.trs.audit;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<AuditEntity, UUID> {
  List<AuditEntity> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);
}
