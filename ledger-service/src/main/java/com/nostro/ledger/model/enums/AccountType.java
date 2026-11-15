package com.nostro.ledger.model.enums;

import lombok.Getter;

@Getter
public enum AccountType {
  ASSET(Side.D),
  LIABILITY(Side.C),
  EQUITY(Side.C),
  INCOME(Side.C),
  EXPENSE(Side.D);

  private final Side side;

  AccountType(Side side) {
    this.side = side;
  }
}
