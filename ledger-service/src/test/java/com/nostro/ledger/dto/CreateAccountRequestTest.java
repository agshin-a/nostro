package com.nostro.ledger.dto;

import static com.nostro.ledger.support.TestData.createAccountRequest;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class CreateAccountRequestTest {

  @Test
  void bankAccountWithNegativeAllowedIsValid() {
    assertThat(
            createAccountRequest()
                .code("BANK:128:SETTLEMENT")
                .allowNegative(true)
                .build()
                .isNegativeAllowedOnlyForBankAccount())
        .isTrue();
  }

  @Test
  void customerAccountWithNegativeIsNotValid() {
    assertThat(
            createAccountRequest()
                .allowNegative(true)
                .build()
                .isNegativeAllowedOnlyForBankAccount())
        .isFalse();
  }

  @Test
  void customerAccountWithoutNegativeIsValid() {
    assertThat(
            createAccountRequest()
                .allowNegative(false)
                .build()
                .isNegativeAllowedOnlyForBankAccount())
        .isTrue();
  }

  @Test
  void missingCodeIsValid() {
    assertThat(
            createAccountRequest()
                .code(null)
                .allowNegative(true)
                .build()
                .isNegativeAllowedOnlyForBankAccount())
        .isTrue();
  }

  @Test
  void customerAccountWithNegativeNotSetIsValid() {
    assertThat(
            createAccountRequest()
                .allowNegative(null)
                .build()
                .isNegativeAllowedOnlyForBankAccount())
        .isTrue();
  }
}
