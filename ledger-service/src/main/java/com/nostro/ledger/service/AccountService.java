package com.nostro.ledger.service;

import static com.nostro.ledger.error.ErrorMessages.ACCOUNT_MISSING;
import static com.nostro.ledger.error.violations.Violations.*;

import com.nostro.ledger.dto.AccountResponse;
import com.nostro.ledger.dto.BalanceDto;
import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.dto.GetAccountResponse;
import com.nostro.ledger.dto.SaveAccountResult;
import com.nostro.ledger.error.exceptions.AccountCodeConflictException;
import com.nostro.ledger.error.exceptions.AccountNotFoundException;
import com.nostro.ledger.model.Account;
import com.nostro.ledger.model.enums.AccountType;
import com.nostro.ledger.repository.AccountRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountService {

  private final AccountRepository accountRepository;

  public SaveAccountResult save(CreateAccountRequest request) {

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
    boolean created = true;
    Account storedAccount = null;
    try {
      storedAccount = accountRepository.create(account);
    } catch (DuplicateKeyException ex) {
      created = false;
      Account retrievedAccount =
          accountRepository
              .findByCode(request.code())
              .orElseThrow(
                  () -> new IllegalStateException(String.format(ACCOUNT_MISSING, request.code())));
      storedAccount = retrievedAccount;
      List<String> violations = new ArrayList<>();
      if (account.getAccountType() != retrievedAccount.getAccountType()) {
        violations.add(TYPE_DIFFERS);
      }
      if (!Objects.equals(account.getCurrency(), retrievedAccount.getCurrency())) {
        violations.add(CURRENCY_DIFFERS);
      }
      if (!violations.isEmpty()) {
        throw new AccountCodeConflictException("account:" + account.getCode(), violations);
      }
    }

    return SaveAccountResult.builder()
        .response(
            AccountResponse.builder()
                .code(storedAccount.getCode())
                .type(storedAccount.getAccountType())
                .normalSide(storedAccount.getAccountType().getSide().getDisplayName())
                .allowNegative(storedAccount.isAllowNegative())
                .balance(BalanceDto.of(storedAccount.getBalance(), storedAccount.getCurrency()))
                .currency(storedAccount.getCurrency())
                .createdAt(storedAccount.getCreatedAt())
                .build())
        .created(created)
        .build();
  }

  public GetAccountResponse getAccount(String code) {
    Account account =
        accountRepository
            .findByCode(code)
            .orElseThrow(() -> new AccountNotFoundException("account:" + code));
    return GetAccountResponse.builder()
        .code(account.getCode())
        .type(account.getAccountType())
        .normalSide(account.getAccountType().getSide().getDisplayName())
        .currency(account.getCurrency())
        .balance(BalanceDto.of(account.getBalance(), account.getCurrency()))
        .readAt(Instant.now().truncatedTo(ChronoUnit.MICROS))
        .build();
  }
}
