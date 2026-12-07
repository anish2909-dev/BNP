package com.bnp.trs.repair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bnp.trs.audit.AuditService;
import com.bnp.trs.common.FailureType;
import com.bnp.trs.common.TransactionStatus;
import com.bnp.trs.transaction.TransactionEntity;
import com.bnp.trs.transaction.TransactionRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RepairServiceTest {
  @Test
  void releasesRepairResolvedByTransactionId() {
    RepairRepository repairs = mock(RepairRepository.class);
    AuditService audit = mock(AuditService.class);
    TransactionEntity transaction =
        new TransactionEntity("TXN-1001", "CUST1001", new BigDecimal("1250.00"), "INR");
    transaction.setStatus(TransactionStatus.REPAIR_REQUIRED);
    RepairEntity repair =
        new RepairEntity(
            transaction, FailureType.BUSINESS, "CODE_NOT_FOUND", "Missing customer code");
    when(repairs.findByTransaction_Id(transaction.getId())).thenReturn(Optional.of(repair));
    RepairService service = new RepairService(repairs, mock(TransactionRepository.class), audit);

    service.release(transaction.getId(), "support.user", "Customer code was created");

    assertEquals(TransactionStatus.RETRY_PENDING, transaction.getStatus());
    assertEquals("RELEASED", repair.getStatus());
    verify(repairs).findByTransaction_Id(transaction.getId());
    verify(audit)
        .record(transaction.getId(), "MANUAL_RELEASE", "support.user", "Customer code was created");
  }
}
