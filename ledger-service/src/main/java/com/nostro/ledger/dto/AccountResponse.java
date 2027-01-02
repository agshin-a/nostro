package com.nostro.ledger.dto;

import com.nostro.ledger.model.enums.AccountType;
import java.time.Instant;
import java.util.Currency;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AccountResponse {
  private String code;
  private AccountType type;
  private String normalSide;
  private boolean allowNegative;
  private BalanceDto balance;
  private Currency currency;

  private Instant createdAt;

}
