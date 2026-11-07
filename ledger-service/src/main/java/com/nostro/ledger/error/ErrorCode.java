package com.nostro.ledger.error;

import lombok.Getter;

@Getter
public enum ErrorCode {
  LDG1001("UNKNOWN_CURRENCY", 400, Category.VALIDATION),
  LDG1002("UNBALANCED_ENTRY", 422, Category.VALIDATION),
  LDG1003("CURRENCY_MISMATCH", 422, Category.VALIDATION),
  LDG1004("IDEMPOTENCY_KEY_REUSED", 422, Category.VALIDATION),
  LDG2001("INSUFFICIENT_FUNDS", 422, Category.BUSINESS),
  LDG2002("ALREADY_REVERSED", 409, Category.BUSINESS),
  LDG2003("ACCOUNT_CODE_CONFLICT", 409, Category.BUSINESS),
  LDG2004("REVERSAL_NOT_ALLOWED", 422, Category.BUSINESS),
  LDG3001("ACCOUNT_NOT_FOUND", 404, Category.NOT_FOUND),
  LDG3002("ENTRY_NOT_FOUND", 404, Category.NOT_FOUND),
  NOS1000("VALIDATION_FAILED", 400, Category.VALIDATION),
  NOS1001("MALFORMED_REQUEST", 400, Category.VALIDATION),
  NOS1002("METHOD_NOT_ALLOWED", 405, Category.VALIDATION),
  NOS1003("UNSUPPORTED_MEDIA_TYPE", 415, Category.VALIDATION),
  NOS3001("ENDPOINT_NOT_FOUND", 404, Category.NOT_FOUND),
  NOS4001("INTERNAL_ERROR", 500, Category.SYSTEM),
  NOS4002("SERVICE_UNAVAILABLE", 503, Category.SYSTEM);

  private final String displayName;
  private final int status;
  private final Category category;

  ErrorCode(String displayName, int status, Category category) {
    this.displayName = displayName;
    this.status = status;
    this.category = category;
  }
}
