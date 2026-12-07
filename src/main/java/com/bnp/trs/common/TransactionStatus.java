package com.bnp.trs.common;

public enum TransactionStatus {
  RECEIVED,
  PROCESSING,
  RETRY_PENDING,
  REPAIR_REQUIRED,
  READY_FOR_DELIVERY,
  COMPLETED
}
