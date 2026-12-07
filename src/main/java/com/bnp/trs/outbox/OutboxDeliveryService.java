package com.bnp.trs.outbox;

import com.bnp.trs.audit.AuditService;
import com.bnp.trs.common.*;
import com.bnp.trs.transaction.*;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxDeliveryService {
  private static final Logger log = LoggerFactory.getLogger(OutboxDeliveryService.class);
  private final OutboxRepository outbox;
  private final TransactionRepository transactions;
  private final AuditService audit;

  public OutboxDeliveryService(OutboxRepository o, TransactionRepository t, AuditService a) {
    outbox = o;
    transactions = t;
    audit = a;
  }

  @Transactional
  public void published(UUID id) {
    OutboxEvent e = outbox.findById(id).orElseThrow();
    TransactionEntity tx = transactions.findById(e.getAggregateId()).orElseThrow();
    e.published();
    tx.setStatus(TransactionStatus.COMPLETED);
    audit.record(
        tx.getId(), "DOWNSTREAM_DELIVERED", "SYSTEM", "Downstream acknowledged event " + id);
    log.info("Transaction {} delivery completed (outbox event {})", tx.getId(), id);
  }

  @Transactional
  public void retry(UUID id, String reason) {
    OutboxEvent e = outbox.findById(id).orElseThrow();
    long delay = Math.min(300, 5L * (1L << Math.min(e.getRetryCount(), 6)));
    e.retry(Instant.now().plusSeconds(delay));
    audit.record(e.getAggregateId(), "DOWNSTREAM_RETRY_SCHEDULED", "SYSTEM", reason);
    log.warn("Scheduled retry {} for outbox event {} in {} seconds", e.getRetryCount(), id, delay);
  }
}
