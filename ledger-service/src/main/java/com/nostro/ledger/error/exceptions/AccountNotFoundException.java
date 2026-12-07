package com.nostro.ledger.error.exceptions;

import lombok.Getter;

@Getter
public class AccountNotFoundException extends RuntimeException {

  private final String target;

  public AccountNotFoundException(String target) {
    this.target = target;
  }
}
