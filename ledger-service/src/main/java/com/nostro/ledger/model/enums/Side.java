package com.nostro.ledger.model.enums;

import lombok.Getter;

@Getter
public enum Side {
  C("CREDIT"),
  D("DEBIT");

  private final String displayName;

  Side(String displayName) {
    this.displayName = displayName;
  }
}
