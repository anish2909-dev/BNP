package com.bnp.trs.repair;

import com.bnp.trs.common.FailureType;
import com.bnp.trs.transaction.TransactionEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transaction_repairs")
public class RepairEntity {
  @Id private UUID id;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "transaction_id", nullable = false, unique = true)
  private TransactionEntity transaction;

  @Enumerated(EnumType.STRING)
  @Column(name = "failure_type", nullable = false)
  private FailureType failureType;

  @Column(name = "error_code", nullable = false)
  private String errorCode;

  @Column(name = "failure_reason", nullable = false, length = 1000)
  private String failureReason;

  @Column(nullable = false)
  private String status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Version private long version;

  protected RepairEntity() {}

  public RepairEntity(TransactionEntity tx, FailureType type, String code, String reason) {
    id = UUID.randomUUID();
    transaction = tx;
    failureType = type;
    errorCode = code;
    failureReason = reason;
    status = "OPEN";
    createdAt = Instant.now();
    updatedAt = createdAt;
  }

  public UUID getId() {
    return id;
  }

  public TransactionEntity getTransaction() {
    return transaction;
  }

  public FailureType getFailureType() {
    return failureType;
  }

  public String getErrorCode() {
    return errorCode;
  }

  public String getFailureReason() {
    return failureReason;
  }

  public String getStatus() {
    return status;
  }

  public void close() {
    status = "RELEASED";
    updatedAt = Instant.now();
  }

  public void reopen(FailureType type, String code, String reason) {
    failureType = type;
    errorCode = code;
    failureReason = reason;
    status = "OPEN";
    updatedAt = Instant.now();
  }
}
