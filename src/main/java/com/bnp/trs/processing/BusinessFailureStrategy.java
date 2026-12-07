package com.bnp.trs.processing;

import com.bnp.trs.integration.CustomerCodeMissingException;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class BusinessFailureStrategy implements FailureHandlingStrategy {
  private final ProcessingOutcomeService outcomes;

  public BusinessFailureStrategy(ProcessingOutcomeService outcomes) {
    this.outcomes = outcomes;
  }

  public boolean supports(RuntimeException exception) {
    return exception instanceof CustomerCodeMissingException;
  }

  public void handle(UUID id, RuntimeException exception) {
    outcomes.businessFailure(id, "CODE_NOT_FOUND", exception.getMessage());
  }
}
