package com.bnp.trs.outbox;

import com.bnp.trs.common.OutboxStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {
  @Id private UUID id;

  @Column(name = "aggregate_id", nullable = false)
  private UUID aggregateId;

  @Column(name = "event_type", nullable = false)
  private String eventType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(nullable = false, columnDefinition = "jsonb")
  private String payload;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OutboxStatus status;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "next_attempt_at")
  private Instant nextAttemptAt;

  @Column(name = "lock_owner")
  private String lockOwner;

  @Column(name = "locked_until")
  private Instant lockedUntil;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "published_at")
  private Instant publishedAt;

  protected OutboxEvent() {}

  public OutboxEvent(UUID aggregateId, String payload) {
    id = UUID.randomUUID();
    this.aggregateId = aggregateId;
    eventType = "TRANSACTION_READY_FOR_DELIVERY";
    this.payload = payload;
    status = OutboxStatus.PENDING;
    retryCount = 0;
    nextAttemptAt = Instant.now();
    createdAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getAggregateId() {
    return aggregateId;
  }

  public String getPayload() {
    return payload;
  }

  public OutboxStatus getStatus() {
    return status;
  }

  public int getRetryCount() {
    return retryCount;
  }

  public void published() {
    status = OutboxStatus.PUBLISHED;
    publishedAt = Instant.now();
  }

  public void retry(Instant next) {
    status = OutboxStatus.PENDING;
    retryCount++;
    nextAttemptAt = next;
    lockOwner = null;
    lockedUntil = null;
  }
}
