package com.bnp.trs.processing;

import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TechnicalFailureStrategy implements FailureHandlingStrategy {
  private final ProcessingOutcomeService outcomes;

  public TechnicalFailureStrategy(ProcessingOutcomeService outcomes) {
    this.outcomes = outcomes;
  }

  public boolean supports(RuntimeException exception) {
    return true;
  }

  public void handle(UUID id, RuntimeException exception) {
    outcomes.technicalFailure(id, exception.getMessage());
  }
}
