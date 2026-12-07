package com.bnp.trs.repair;

import com.bnp.trs.audit.AuditService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repairs")
public class RepairController {
  private final RepairService service;
  private final AuditService audit;

  public RepairController(RepairService s, AuditService a) {
    service = s;
    audit = a;
  }

  @GetMapping
  public Page<RepairView> list(
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable p) {
    return service.list(p).map(RepairView::from);
  }

  @GetMapping("/{transactionId}")
  public RepairView getByTransactionId(@PathVariable UUID transactionId) {
    return RepairView.from(service.getByTransactionId(transactionId));
  }

  @PostMapping("/{transactionId}/release")
  public ResponseEntity<ReleaseResponse> release(
      @PathVariable UUID transactionId,
      @Valid @RequestBody ReleaseRequest r,
      @RequestHeader(value = "X-Operator-Id", defaultValue = "local-support-user") String actor) {
    service.release(transactionId, actor, r.remarks());
    return ResponseEntity.accepted()
        .body(
            new ReleaseResponse(
                transactionId, "ACCEPTED", "Repair release accepted for reprocessing"));
  }

  @PostMapping("/bulk-release")
  public ResponseEntity<RepairService.BulkReleaseResult> bulk(
      @Valid @RequestBody BulkReleaseRequest r,
      @RequestHeader(value = "X-Operator-Id", defaultValue = "local-support-user") String actor) {
    return ResponseEntity.accepted()
        .body(service.bulkRelease(r.transactionIds(), actor, r.remarks()));
  }

  @GetMapping("/{transactionId}/history")
  public List<AuditView> history(@PathVariable UUID transactionId) {
    service.getByTransactionId(transactionId);
    return audit.history(transactionId).stream()
        .map(
            a -> new AuditView(a.getAction(), a.getPerformedBy(), a.getRemarks(), a.getCreatedAt()))
        .toList();
  }

  public record ReleaseRequest(@NotBlank String remarks) {}

  public record ReleaseResponse(UUID transactionId, String status, String message) {}

  public record BulkReleaseRequest(@NotEmpty List<UUID> transactionIds, @NotBlank String remarks) {}

  public record RepairView(
      UUID repairId,
      UUID transactionId,
      String transactionRef,
      String customerId,
      String failureType,
      String errorCode,
      String reason,
      String status,
      Instant createdAt) {
    static RepairView from(RepairEntity r) {
      var t = r.getTransaction();
      return new RepairView(
          r.getId(),
          t.getId(),
          t.getTransactionRef(),
          t.getCustomerId(),
          r.getFailureType().name(),
          r.getErrorCode(),
          r.getFailureReason(),
          r.getStatus(),
          t.getCreatedAt());
    }
  }

  public record AuditView(String action, String performedBy, String remarks, Instant createdAt) {}
}
