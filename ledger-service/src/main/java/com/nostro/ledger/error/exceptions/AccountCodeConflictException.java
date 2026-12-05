package com.nostro.ledger.error.exceptions;

import java.util.List;
import lombok.Getter;

@Getter
public class AccountCodeConflictException extends RuntimeException {
  private final String target;
  private final List<String> violations;

  public AccountCodeConflictException(String target, List<String> violations) {
    this.target = target;
    this.violations = List.copyOf(violations);
  }
}
