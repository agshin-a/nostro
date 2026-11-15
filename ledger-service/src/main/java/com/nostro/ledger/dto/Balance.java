package com.nostro.ledger.dto;

import java.math.BigDecimal;
import java.util.Currency;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Balance {
  private String value;
  private Currency currency;

  public static Balance of(long minorUnits, Currency currency) {
    int dec = currency.getDefaultFractionDigits();
    String finalResult = BigDecimal.valueOf(minorUnits, dec).toPlainString();
    return Balance.builder().value(finalResult).currency(currency).build();
  }
}
