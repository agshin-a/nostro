package com.nostro.ledger.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.nostro.ledger.model.enums.AccountType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

public class ValidEnumValidatorTest {

  record TypeHolder(@ValidEnum(enumClass = AccountType.class) String type) {}

  private Validator validator;

  @BeforeEach
  void setUp() {
    this.validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @ParameterizedTest
  @EnumSource(AccountType.class)
  void everyAccountTypeIsValid(AccountType type) {
    var violations = validator.validate(new TypeHolder(type.name()));
    assertThat(violations).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"SAVINGS", "asset"})
  void unknownOrLowercaseTypeIsInvalid(String type) {
    var violations = validator.validate(new TypeHolder(type));
    assertThat(violations).hasSize(1);
  }

  @ParameterizedTest
  @NullSource
  void nullTypeIsValid(String type) {
    var violations = validator.validate(new TypeHolder(type));
    assertThat(violations).isEmpty();
  }
}
