package com.bnp.trs.transaction;

import com.bnp.trs.common.TransactionStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "transactions",
    uniqueConstraints =
        @UniqueConstraint(name = "uk_transaction_ref", columnNames = "transaction_ref"))
public class TransactionEntity {
  @Id private UUID id;

  @Column(name = "transaction_ref", nullable = false, length = 80)
  private String transactionRef;

  @Column(name = "customer_id", nullable = false, length = 80)
  private String customerId;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency;

  @Column(name = "customer_code", length = 100)
  private String customerCode;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private TransactionStatus status;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Version private long version;

  @Column(name = "next_attempt_at")
  private Instant nextAttemptAt;

  @Column(name = "lock_owner")
  private String lockOwner;

  @Column(name = "locked_until")
  private Instant lockedUntil;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected TransactionEntity() {}

  public TransactionEntity(String ref, String customerId, BigDecimal amount, String currency) {
    this.id = UUID.randomUUID();
    this.transactionRef = ref;
    this.customerId = customerId;
    this.amount = amount;
    this.currency = currency;
    this.status = TransactionStatus.RECEIVED;
    this.createdAt = Instant.now();
    this.updatedAt = this.createdAt;
  }

  @PreUpdate
  void touch() {
    updatedAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public String getTransactionRef() {
    return transactionRef;
  }

  public String getCustomerId() {
    return customerId;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public String getCustomerCode() {
    return customerCode;
  }

  public TransactionStatus getStatus() {
    return status;
  }

  public int getRetryCount() {
    return retryCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setStatus(TransactionStatus s) {
    this.status = s;
  }

  public void setCustomerCode(String c) {
    this.customerCode = c;
  }

  public void incrementRetry() {
    this.retryCount++;
  }

  public void setNextAttemptAt(Instant t) {
    this.nextAttemptAt = t;
  }

  public void clearLease() {
    this.lockOwner = null;
    this.lockedUntil = null;
  }
}
