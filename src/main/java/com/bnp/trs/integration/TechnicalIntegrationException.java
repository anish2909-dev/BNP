package com.bnp.trs.integration;

public class TechnicalIntegrationException extends RuntimeException {
  public TechnicalIntegrationException(String message) {
    super(message);
  }

  public TechnicalIntegrationException(String message, Throwable cause) {
    super(message, cause);
  }
}
