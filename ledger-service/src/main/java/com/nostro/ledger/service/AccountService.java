package com.nostro.ledger.service;

import com.nostro.ledger.dto.AccountResponse;
import com.nostro.ledger.dto.Balance;
import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.model.Account;
import com.nostro.ledger.model.enums.AccountType;
import com.nostro.ledger.repository.AccountRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Currency;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountService {

  private final AccountRepository accountRepository;

  public AccountResponse save(CreateAccountRequest request) {

    Account account =
        Account.builder()
            .accountId(UUID.randomUUID())
            .code(request.code())
            .accountType(AccountType.valueOf(request.type()))
            .currency(Currency.getInstance(request.currency()))
            .allowNegative(request.allowNegative() == null ? false : request.allowNegative())
            .balance(0)
            .createdAt(Instant.now().truncatedTo(ChronoUnit.MICROS))
            .createdBy("system")
            .build();

    accountRepository.create(account);

    return AccountResponse.builder()
        .code(account.getCode())
        .type(account.getAccountType())
        .normalSide(account.getAccountType().getSide().getDisplayName())
        .allowNegative(account.isAllowNegative())
        .balance(Balance.of(account.getBalance(), account.getCurrency()))
        .currency(account.getCurrency())
        .createdAt(account.getCreatedAt())
        .build();
  }
}
