package com.nostro.ledger.support;

import static com.nostro.ledger.support.TestConstants.DEFAULT_CODE;
import static com.nostro.ledger.support.TestConstants.DEFAULT_CURRENCY;

import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.model.Account;
import com.nostro.ledger.model.enums.AccountType;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;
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

  public static Account.AccountBuilder account() {
    return Account.builder()
        .accountId(UUID.randomUUID())
        .code(DEFAULT_CODE)
        .accountType(AccountType.LIABILITY)
        .currency(Currency.getInstance(DEFAULT_CURRENCY))
        .allowNegative(false)
        .balance(1233)
        .createdAt(Instant.now())
        .createdBy("system");
  }
}
