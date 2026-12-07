package com.bnp.trs.outbox;

import com.bnp.trs.integration.DownstreamClient;
import com.bnp.trs.processing.ClaimService;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxPublisher {
  private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
  private final ClaimService claims;
  private final OutboxRepository repository;
  private final DownstreamClient client;
  private final OutboxDeliveryService delivery;

  public OutboxPublisher(
      ClaimService c, OutboxRepository r, DownstreamClient d, OutboxDeliveryService s) {
    claims = c;
    repository = r;
    client = d;
    delivery = s;
  }

  @Scheduled(fixedDelayString = "${workers.outbox.delay-ms:2000}")
  public void publish() {
    List<UUID> ids = claims.claimOutbox("outbox-worker-1", 10);
    for (UUID id : ids) {
      try {
        OutboxEvent event = repository.findById(id).orElseThrow();
        client.send(event);
        delivery.published(id);
      } catch (Exception ex) {
        log.warn("Delivery failed for outbox event {} with {}", id, ex.getClass().getSimpleName());
        try {
          delivery.retry(id, ex.getMessage());
        } catch (Exception retryEx) {
          log.error(
              "Could not reschedule outbox event {}. Lease expiry will allow recovery.",
              id,
              retryEx);
        }
      }
    }
  }
}
