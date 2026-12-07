package com.bnp.trs.processing;

import static org.mockito.Mockito.*;

import com.bnp.trs.integration.CustomerCodeMissingException;
import com.bnp.trs.integration.TechnicalIntegrationException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FailureHandlingServiceTest {
  @Test
  void routesMissingCustomerCodeToBusinessStrategy() {
    UUID id = UUID.randomUUID();
    ProcessingOutcomeService outcomes = mock(ProcessingOutcomeService.class);
    FailureHandlingService service =
        new FailureHandlingService(
            List.of(new BusinessFailureStrategy(outcomes), new TechnicalFailureStrategy(outcomes)));

    service.handle(id, new CustomerCodeMissingException("code missing"));

    verify(outcomes).businessFailure(id, "CODE_NOT_FOUND", "code missing");
    verify(outcomes, never()).technicalFailure(any(), anyString());
  }

  @Test
  void routesInfrastructureFailureToTechnicalStrategy() {
    UUID id = UUID.randomUUID();
    ProcessingOutcomeService outcomes = mock(ProcessingOutcomeService.class);
    FailureHandlingService service =
        new FailureHandlingService(
            List.of(new BusinessFailureStrategy(outcomes), new TechnicalFailureStrategy(outcomes)));

    service.handle(id, new TechnicalIntegrationException("service unavailable"));

    verify(outcomes).technicalFailure(id, "service unavailable");
    verify(outcomes, never()).businessFailure(any(), anyString(), anyString());
  }
}
