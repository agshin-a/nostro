package com.nostro.ledger.error;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ErrorMessages {
  public static final String ACCOUNT_MISSING =
      "Account with code '%s' was not found after a duplicate key error";
}
