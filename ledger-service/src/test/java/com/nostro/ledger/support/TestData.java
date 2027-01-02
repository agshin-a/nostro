package com.nostro.ledger.support;

import static com.nostro.ledger.support.TestConstants.DEFAULT_CODE;
import static com.nostro.ledger.support.TestConstants.DEFAULT_CURRENCY;

import com.nostro.ledger.dto.AmountDto;
import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.dto.JournalEntryRequest;
import com.nostro.ledger.dto.PostingsDto;
import com.nostro.ledger.model.Account;
import com.nostro.ledger.model.enums.AccountType;
import com.nostro.ledger.model.enums.BusinessType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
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

  public static JournalEntryRequest.JournalEntryRequestBuilder journalEntryRequest() {
    return JournalEntryRequest.builder()
        .businessType(BusinessType.TRANSFER_INTERNAL.name())
        .reference("TRF-2026-000777")
        .effectiveDate(LocalDate.now())
        .postings(
            List.of(
                PostingsDto.builder()
                    .account("CUST:B:AVAILABLE")
                    .side("D")
                    .amount(AmountDto.builder().value("31.00").currency("PLN").build())
                    .build(),
                PostingsDto.builder()
                    .account("CUST:A:AVAILABLE")
                    .side("C")
                    .amount(AmountDto.builder().value("31.00").currency("PLN").build())
                    .build()));
  }

  public static AmountDto.AmountDtoBuilder amountDtoRequest() {
    return AmountDto.builder().currency("PLN").value("31.00");
  }

  public static PostingsDto posting(String side, String value, String currency) {
    return PostingsDto.builder()
        .account("CUST:A:AVAILABLE")
        .side(side)
        .amount(AmountDto.builder().value(value).currency(currency).build())
        .build();
  }
}
