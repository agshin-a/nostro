package com.nostro.ledger.error.violations;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Violations {
  public static final String TYPE_DIFFERS = "TYPE_DIFFERS";
  public static final String CURRENCY_DIFFERS = "CURRENCY_DIFFERS";
  public static final String ACCOUNT_NOT_FOUND = "ACCOUNT_NOT_FOUND";
  public static final String UNREADABLE = "UNREADABLE";
  public static final String WRONG_TYPE = "WRONG_TYPE";
  public static final String REQUIRED = "REQUIRED";
  public static final String TOO_LONG = "TOO_LONG";
  public static final String DEBIT_NOT_EQUAL_CREDIT = "DEBIT_NOT_EQUAL_CREDIT";
}
