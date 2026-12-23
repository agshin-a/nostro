package com.nostro.ledger.dto;

import java.math.BigDecimal;
import java.util.Currency;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BalanceDto {
  private String value;
  private Currency currency;

  public static BalanceDto of(long minorUnits, Currency currency) {
    int dec = currency.getDefaultFractionDigits();
    String finalResult = BigDecimal.valueOf(minorUnits, dec).toPlainString();
    return BalanceDto.builder().value(finalResult).currency(currency).build();
  }
}
