package com.nostro.ledger.support;

import static com.nostro.ledger.support.TestConstants.DEFAULT_CODE;
import static com.nostro.ledger.support.TestConstants.DEFAULT_CURRENCY;

import com.nostro.ledger.dto.CreateAccountRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TestData {

  public static CreateAccountRequest.CreateAccountRequestBuilder createAccountRequest() {
    return CreateAccountRequest.builder()
        .code(DEFAULT_CODE)
        .type("LIABILITY")
        .currency(DEFAULT_CURRENCY);
  }
}
