package com.bnp.trs.processing;

import java.util.UUID;

public interface FailureHandlingStrategy {
  boolean supports(RuntimeException exception);

  void handle(UUID transactionId, RuntimeException exception);
}
