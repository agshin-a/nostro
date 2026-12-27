package com.nostro.ledger.validation;

import com.nostro.ledger.dto.AmountDto;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.math.BigDecimal;
import java.util.Currency;

public class DecimalsValidator implements ConstraintValidator<ValidDecimals, AmountDto> {
  @Override
  public boolean isValid(AmountDto amount, ConstraintValidatorContext context) {

    int unit;
    try {
      unit = Currency.getInstance(amount.currency()).getDefaultFractionDigits();
    } catch (IllegalArgumentException | NullPointerException ex) {
      return true;
    }

    int requestedUnit = new BigDecimal(amount.value()).scale();

    if (unit == requestedUnit) {
      return true;
    }
    context.disableDefaultConstraintViolation();
    context
        .buildConstraintViolationWithTemplate("{WRONG_DECIMALS}")
        .addPropertyNode("value")
        .addConstraintViolation();
    return false;
  }
}
