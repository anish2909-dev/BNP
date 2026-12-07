package com.bnp.trs.transaction;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {
  private final TransactionIntakeService service;

  public TransactionController(TransactionIntakeService service) {
    this.service = service;
  }

  @PostMapping
  public ResponseEntity<TransactionDtos.AcceptedResponse> create(
      @Valid @RequestBody TransactionDtos.CreateRequest request) {
    TransactionEntity e = service.accept(request);
    return ResponseEntity.accepted()
        .location(URI.create("/api/v1/transactions/" + e.getId()))
        .body(
            new TransactionDtos.AcceptedResponse(
                e.getId(), e.getTransactionRef(), e.getStatus().name(), "Accepted for processing"));
  }

  @GetMapping("/{id}")
  public TransactionDtos.TransactionResponse get(@PathVariable UUID id) {
    return TransactionDtos.TransactionResponse.from(service.get(id));
  }
}
