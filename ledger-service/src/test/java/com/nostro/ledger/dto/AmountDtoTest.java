package com.nostro.ledger.dto;

import static com.nostro.ledger.support.TestData.amountDtoRequest;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class AmountDtoTest {

  @Test
  public void plnWithTwoDecimalsIsValid() {
    assertThat(amountDtoRequest().build().isDecimalsMatchingCurrency()).isTrue();
  }

  @Test
  public void plnWithThreeDecimalsIsNotValid() {
    assertThat(amountDtoRequest().value("12.345").build().isDecimalsMatchingCurrency()).isFalse();
  }
}
