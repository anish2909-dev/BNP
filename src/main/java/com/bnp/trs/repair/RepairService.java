package com.bnp.trs.repair;

import com.bnp.trs.audit.AuditService;
import com.bnp.trs.common.TransactionStatus;
import com.bnp.trs.transaction.TransactionEntity;
import com.bnp.trs.transaction.TransactionRepository;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepairService {
  private static final Logger log = LoggerFactory.getLogger(RepairService.class);
  private final RepairRepository repairs;
  private final TransactionRepository transactions;
  private final AuditService audit;

  public RepairService(RepairRepository r, TransactionRepository t, AuditService a) {
    repairs = r;
    transactions = t;
    audit = a;
  }

  @Transactional(readOnly = true)
  public Page<RepairEntity> list(Pageable pageable) {
    return repairs.findAll(pageable);
  }

  @Transactional(readOnly = true)
  public RepairEntity getByTransactionId(UUID transactionId) {
    return repairs
        .findByTransaction_Id(transactionId)
        .orElseThrow(() -> new IllegalArgumentException("Repair not found"));
  }

  @Transactional
  public void release(UUID transactionId, String actor, String remarks) {
    RepairEntity repair =
        repairs
            .findByTransaction_Id(transactionId)
            .orElseThrow(() -> new IllegalArgumentException("Repair not found for transaction"));
    TransactionEntity tx = repair.getTransaction();
    if (tx.getStatus() != TransactionStatus.REPAIR_REQUIRED || !"OPEN".equals(repair.getStatus())) {
      log.warn(
          "Rejected release for transaction {} with repair status {}",
          transactionId,
          repair.getStatus());
      throw new IllegalStateException("Only open repair-required transactions can be released");
    }
    repair.close();
    tx.setStatus(TransactionStatus.RETRY_PENDING);
    tx.setNextAttemptAt(Instant.now());
    audit.record(tx.getId(), "MANUAL_RELEASE", actor, remarks);
    log.info("Released repair {} for transaction {}", repair.getId(), tx.getId());
  }

  @Transactional
  public BulkReleaseResult bulkRelease(List<UUID> transactionIds, String actor, String remarks) {
    int accepted = 0, rejected = 0;
    for (UUID transactionId : new LinkedHashSet<>(transactionIds)) {
      Optional<RepairEntity> opt = repairs.findByTransaction_Id(transactionId);
      if (opt.isPresent()) {
        RepairEntity r = opt.get();
        if (r.getTransaction().getStatus() == TransactionStatus.REPAIR_REQUIRED
            && "OPEN".equals(r.getStatus())) {
          release(transactionId, actor, remarks);
          accepted++;
        } else rejected++;
      } else rejected++;
    }
    log.info(
        "Bulk repair release completed: requested={}, accepted={}, rejected={}",
        transactionIds.size(),
        accepted,
        rejected);
    return new BulkReleaseResult(transactionIds.size(), accepted, rejected);
  }

  public record BulkReleaseResult(int requested, int accepted, int rejected) {}
}
