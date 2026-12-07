package com.bnp.trs.integration;

public class CustomerCodeMissingException extends RuntimeException {
  public CustomerCodeMissingException(String message) {
    super(message);
  }
}
