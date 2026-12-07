package com.bnp.trs.repair;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bnp.trs.audit.AuditService;
import com.bnp.trs.common.FailureType;
import com.bnp.trs.transaction.TransactionEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RepairControllerTest {
  @Test
  void returnsRepairDetailsByTransactionId() throws Exception {
    RepairService service = mock(RepairService.class);
    TransactionEntity transaction =
        new TransactionEntity("TXN-1001", "CUST1001", new BigDecimal("1250.00"), "INR");
    RepairEntity repair =
        new RepairEntity(
            transaction, FailureType.BUSINESS, "CODE_NOT_FOUND", "Missing customer code");
    when(service.getByTransactionId(transaction.getId())).thenReturn(repair);
    MockMvc mvc =
        MockMvcBuilders.standaloneSetup(new RepairController(service, mock(AuditService.class)))
            .build();

    mvc.perform(get("/api/v1/repairs/{transactionId}", transaction.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.transactionId").value(transaction.getId().toString()))
        .andExpect(jsonPath("$.repairId").value(repair.getId().toString()))
        .andExpect(jsonPath("$.errorCode").value("CODE_NOT_FOUND"));
  }

  @Test
  void returnsJsonConfirmationWhenRepairIsReleased() throws Exception {
    RepairService service = mock(RepairService.class);
    UUID transactionId = UUID.randomUUID();
    MockMvc mvc =
        MockMvcBuilders.standaloneSetup(new RepairController(service, mock(AuditService.class)))
            .build();

    mvc.perform(
            post("/api/v1/repairs/{transactionId}/release", transactionId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"remarks\":\"Customer code was created\"}")
                .header("X-Operator-Id", "support.user"))
        .andExpect(status().isAccepted())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.transactionId").value(transactionId.toString()))
        .andExpect(jsonPath("$.status").value("ACCEPTED"))
        .andExpect(jsonPath("$.message").value("Repair release accepted for reprocessing"));

    verify(service).release(transactionId, "support.user", "Customer code was created");
  }

  @Test
  void bulkReleaseAcceptsTransactionIds() throws Exception {
    RepairService service = mock(RepairService.class);
    UUID transactionId = UUID.randomUUID();
    when(service.bulkRelease(List.of(transactionId), "support.user", "Customer codes were created"))
        .thenReturn(new RepairService.BulkReleaseResult(1, 1, 0));
    MockMvc mvc =
        MockMvcBuilders.standaloneSetup(new RepairController(service, mock(AuditService.class)))
            .build();

    mvc.perform(
            post("/api/v1/repairs/bulk-release")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"transactionIds\":[\""
                        + transactionId
                        + "\"],\"remarks\":\"Customer codes were created\"}")
                .header("X-Operator-Id", "support.user"))
        .andExpect(status().isAccepted())
        .andExpect(jsonPath("$.requested").value(1))
        .andExpect(jsonPath("$.accepted").value(1))
        .andExpect(jsonPath("$.rejected").value(0));
  }
}
