package com.bnp.trs.processing;

import com.bnp.trs.audit.AuditService;
import com.bnp.trs.common.*;
import com.bnp.trs.outbox.*;
import com.bnp.trs.repair.*;
import com.bnp.trs.transaction.*;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ProcessingOutcomeService {
  private static final Logger log = LoggerFactory.getLogger(ProcessingOutcomeService.class);
  private final TransactionRepository txRepo;
  private final RepairRepository repairRepo;
  private final OutboxRepository outboxRepo;
  private final AuditService audit;
  private final JsonMapper mapper;

  public ProcessingOutcomeService(
      TransactionRepository t,
      RepairRepository r,
      OutboxRepository o,
      AuditService a,
      JsonMapper m) {
    txRepo = t;
    repairRepo = r;
    outboxRepo = o;
    audit = a;
    mapper = m;
  }

  @Transactional
  public void success(UUID id, String code) {
    TransactionEntity tx = txRepo.findById(id).orElseThrow();
    if (tx.getStatus() != TransactionStatus.PROCESSING) {
      log.debug("Ignoring success outcome for transaction {} in status {}", id, tx.getStatus());
      return;
    }
    tx.setCustomerCode(code);
    tx.setStatus(TransactionStatus.READY_FOR_DELIVERY);
    tx.clearLease();
    String payload =
        mapper.writeValueAsString(
            new DeliveryPayload(
                tx.getId(),
                tx.getTransactionRef(),
                tx.getCustomerId(),
                code,
                tx.getAmount(),
                tx.getCurrency()));
    outboxRepo.save(new OutboxEvent(tx.getId(), payload));
    audit.record(
        id,
        "ENRICHED_OUTBOX_CREATED",
        "SYSTEM",
        "Customer code retrieved; delivery event persisted");
    log.info("Transaction {} is ready for delivery; outbox event created", id);
  }

  @Transactional
  public void businessFailure(UUID id, String code, String reason) {
    TransactionEntity tx = txRepo.findById(id).orElseThrow();
    tx.setStatus(TransactionStatus.REPAIR_REQUIRED);
    tx.clearLease();
    repairRepo
        .findByTransaction_Id(id)
        .ifPresentOrElse(
            r -> r.reopen(FailureType.BUSINESS, code, reason),
            () -> repairRepo.save(new RepairEntity(tx, FailureType.BUSINESS, code, reason)));
    audit.record(id, "PARKED_BUSINESS_FAILURE", "SYSTEM", reason);
    log.info("Transaction {} requires business repair ({})", id, code);
  }

  @Transactional
  public void technicalFailure(UUID id, String reason) {
    TransactionEntity tx = txRepo.findById(id).orElseThrow();
    tx.incrementRetry();
    tx.clearLease();
    if (tx.getRetryCount() <= 5) {
      tx.setStatus(TransactionStatus.RETRY_PENDING);
      long delay = Math.min(300, 5L * (1L << Math.min(tx.getRetryCount() - 1, 6)));
      tx.setNextAttemptAt(Instant.now().plusSeconds(delay));
      audit.record(id, "TECHNICAL_RETRY_SCHEDULED", "SYSTEM", reason);
      log.warn(
          "Scheduled retry {} for transaction {} in {} seconds", tx.getRetryCount(), id, delay);
    } else {
      tx.setStatus(TransactionStatus.REPAIR_REQUIRED);
      repairRepo
          .findByTransaction_Id(id)
          .ifPresentOrElse(
              r -> r.reopen(FailureType.TECHNICAL, "RETRY_LIMIT_EXCEEDED", reason),
              () ->
                  repairRepo.save(
                      new RepairEntity(tx, FailureType.TECHNICAL, "RETRY_LIMIT_EXCEEDED", reason)));
      audit.record(id, "PARKED_AFTER_RETRY_LIMIT", "SYSTEM", reason);
      log.warn("Transaction {} parked after reaching the retry limit", id);
    }
  }

  public record DeliveryPayload(
      UUID transactionId,
      String transactionRef,
      String customerId,
      String customerCode,
      java.math.BigDecimal amount,
      String currency) {}
}
