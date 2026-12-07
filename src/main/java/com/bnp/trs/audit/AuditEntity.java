package com.bnp.trs.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transaction_audit")
public class AuditEntity {
  @Id private UUID id;

  @Column(name = "transaction_id", nullable = false)
  private UUID transactionId;

  @Column(nullable = false)
  private String action;

  @Column(name = "performed_by", nullable = false)
  private String performedBy;

  @Column(length = 1000)
  private String remarks;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected AuditEntity() {}

  public AuditEntity(UUID tx, String action, String actor, String remarks) {
    id = UUID.randomUUID();
    transactionId = tx;
    this.action = action;
    performedBy = actor;
    this.remarks = remarks;
    createdAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getTransactionId() {
    return transactionId;
  }

  public String getAction() {
    return action;
  }

  public String getPerformedBy() {
    return performedBy;
  }

  public String getRemarks() {
    return remarks;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
