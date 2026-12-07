package com.bnp.trs.processing;

import com.bnp.trs.transaction.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TransactionProcessingWorker {
  private static final Logger log = LoggerFactory.getLogger(TransactionProcessingWorker.class);
  private final ClaimService claims;
  private final TransactionRepository txRepo;
  private final TransactionProcessingService processor;

  public TransactionProcessingWorker(
      ClaimService c, TransactionRepository r, TransactionProcessingService p) {
    claims = c;
    txRepo = r;
    processor = p;
  }

  @Scheduled(fixedDelayString = "${workers.transaction.delay-ms:2000}")
  public void poll() {
    List<UUID> ids = claims.claimTransactions("transaction-worker-1", 10);
    for (UUID id : ids) {
      try {
        TransactionEntity tx = txRepo.findById(id).orElseThrow();
        processor.process(id, tx.getCustomerId());
      } catch (Exception ex) {
        log.error(
            "Could not process claimed transaction {}. Lease expiry will allow recovery.", id, ex);
      }
    }
  }
}
