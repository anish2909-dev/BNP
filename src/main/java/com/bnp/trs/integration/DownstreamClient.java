package com.bnp.trs.integration;

import com.bnp.trs.outbox.OutboxEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class DownstreamClient {
  private final RestClient client;

  public DownstreamClient(
      RestClient.Builder builder, @Value("${integration.downstream.base-url}") String url) {
    this.client = builder.baseUrl(url).build();
  }

  public void send(OutboxEvent event) {
    try {
      client
          .post()
          .uri("/external/transactions")
          .contentType(MediaType.APPLICATION_JSON)
          .header("Idempotency-Key", event.getId().toString())
          .body(event.getPayload())
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientResponseException | ResourceAccessException ex) {
      throw new TechnicalIntegrationException("Downstream delivery failed: " + ex.getMessage(), ex);
    }
  }
}
