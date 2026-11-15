package com.nostro.ledger.model;

import com.nostro.ledger.model.enums.AccountType;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Account {
  private UUID accountId;
  private String code;
  private AccountType accountType;
  private Currency currency;
  private boolean allowNegative;
  private long balance;
  private Instant createdAt;
  private String createdBy;
}
