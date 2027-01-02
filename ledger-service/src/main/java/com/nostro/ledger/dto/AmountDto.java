package com.nostro.ledger.dto;

import com.nostro.ledger.validation.ValidCurrency;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.Currency;
import lombok.Builder;

@Builder
public record AmountDto(
    @NotBlank @Positive(message = "{OUT_OF_RANGE}") String value,
    @NotBlank @ValidCurrency String currency) {

  @AssertTrue(message = "{WRONG_DECIMALS}")
  public boolean isDecimalsMatchingCurrency() {
    int unit = Currency.getInstance(currency).getDefaultFractionDigits();
    int requestedUnit = new BigDecimal(value).scale();

    if (unit == requestedUnit) {
      return true;
    }
    return false;
  }
}
