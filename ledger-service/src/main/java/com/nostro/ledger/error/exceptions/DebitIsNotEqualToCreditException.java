package com.nostro.ledger.error.exceptions;

import lombok.Getter;

@Getter
public class DebitIsNotEqualToCreditException extends RuntimeException {

  private final String target;

  public DebitIsNotEqualToCreditException(String target) {
    this.target = target;
  }
}
