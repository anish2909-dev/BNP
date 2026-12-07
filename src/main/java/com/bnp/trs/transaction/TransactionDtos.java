package com.bnp.trs.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class TransactionDtos {
  private TransactionDtos() {}

  public record CreateRequest(
      @NotBlank String transactionRef,
      @NotBlank String customerId,
      @NotNull @DecimalMin("0.01") BigDecimal amount,
      @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}

  public record AcceptedResponse(
      UUID transactionId, String transactionRef, String status, String message) {}

  public record TransactionResponse(
      UUID id,
      String transactionRef,
      String customerId,
      BigDecimal amount,
      String currency,
      String customerCode,
      String status,
      int retryCount,
      Instant createdAt) {
    static TransactionResponse from(TransactionEntity e) {
      return new TransactionResponse(
          e.getId(),
          e.getTransactionRef(),
          e.getCustomerId(),
          e.getAmount(),
          e.getCurrency(),
          e.getCustomerCode(),
          e.getStatus().name(),
          e.getRetryCount(),
          e.getCreatedAt());
    }
  }
}
