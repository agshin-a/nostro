package com.nostro.ledger.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CurrencyValidatorTest {

  private CurrencyValidator validator;

  @BeforeEach
  void setUp() {
    this.validator = new CurrencyValidator();
  }

  @Test
  void currencyPLNIsValid() {

    assertThat(validator.isValid("PLN", null)).isTrue();
  }

  @Test
  void currencyNullIsValid() {
    assertThat(validator.isValid(null, null)).isTrue();
  }

  @Test
  void currencyEURIsValid() {
    assertThat(validator.isValid("EUR", null)).isTrue();
  }

  @Test
  void currencyXYZIsInvalid() {
    assertThat(validator.isValid("XYZ", null)).isFalse();
  }

  @Test
  void emptyCurrencyIsInvalid() {
    assertThat(validator.isValid("", null)).isFalse();
  }

  @Test
  void lowerCaseCurrencyIsInvalid() {
    assertThat(validator.isValid("pln", null)).isFalse();
  }
}
