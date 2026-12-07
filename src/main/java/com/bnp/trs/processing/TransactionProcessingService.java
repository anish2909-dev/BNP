package com.bnp.trs.processing;

import com.bnp.trs.integration.GetCodeClient;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TransactionProcessingService {
  private static final Logger log = LoggerFactory.getLogger(TransactionProcessingService.class);
  private final GetCodeClient getCode;
  private final ProcessingOutcomeService outcomes;
  private final FailureHandlingService failureHandling;

  public TransactionProcessingService(
      GetCodeClient getCode,
      ProcessingOutcomeService outcomes,
      FailureHandlingService failureHandling) {
    this.getCode = getCode;
    this.outcomes = outcomes;
    this.failureHandling = failureHandling;
  }

  public void process(UUID id, String customerId) {
    log.debug("Starting transaction processing for {}", id);
    try {
      outcomes.success(id, getCode.getCode(customerId));
    } catch (RuntimeException exception) {
      log.warn(
          "Transaction {} processing failed with {}", id, exception.getClass().getSimpleName());
      failureHandling.handle(id, exception);
    }
  }
}
