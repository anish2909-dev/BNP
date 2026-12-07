package com.bnp.trs.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class GetCodeClient {
  private final RestClient client;

  public GetCodeClient(
      RestClient.Builder builder, @Value("${integration.get-code.base-url}") String baseUrl) {
    this.client = builder.baseUrl(baseUrl).build();
  }

  public String getCode(String customerId) {
    try {
      GetCodeResponse response =
          client
              .get()
              .uri("/external/customers/{id}/code", customerId)
              .retrieve()
              .body(GetCodeResponse.class);
      if (response == null || response.customerCode() == null || response.customerCode().isBlank())
        throw new TechnicalIntegrationException("Empty getCode response");
      return response.customerCode();
    } catch (RestClientResponseException ex) {
      String body = ex.getResponseBodyAsString();
      if (ex.getStatusCode().value() == 404 && body.contains("CODE_NOT_FOUND"))
        throw new CustomerCodeMissingException("Customer code is not available");
      throw new TechnicalIntegrationException(
          "getCode returned HTTP " + ex.getStatusCode().value());
    } catch (ResourceAccessException ex) {
      throw new TechnicalIntegrationException("getCode timeout or connection failure", ex);
    }
  }

  public record GetCodeResponse(String customerId, String customerCode) {}
}
