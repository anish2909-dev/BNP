package com.bnp.trs.processing;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class FailureHandlingService {
  private final List<FailureHandlingStrategy> strategies;

  public FailureHandlingService(List<FailureHandlingStrategy> strategies) {
    this.strategies = strategies;
  }

  public void handle(UUID transactionId, RuntimeException exception) {
    strategies.stream()
        .filter(s -> s.supports(exception))
        .findFirst()
        .orElseThrow(
            () -> new IllegalStateException("No failure strategy for " + exception.getClass()))
        .handle(transactionId, exception);
  }
}
