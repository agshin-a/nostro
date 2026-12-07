package com.nostro.ledger.service;

import static com.nostro.ledger.error.violations.Violations.*;
import static com.nostro.ledger.model.enums.AccountType.ASSET;
import static com.nostro.ledger.model.enums.AccountType.EQUITY;
import static com.nostro.ledger.support.TestConstants.DEFAULT_CODE;
import static com.nostro.ledger.support.TestData.account;
import static com.nostro.ledger.support.TestData.createAccountRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.dto.SaveAccountResult;
import com.nostro.ledger.error.exceptions.AccountCodeConflictException;
import com.nostro.ledger.error.exceptions.AccountNotFoundException;
import com.nostro.ledger.model.Account;
import com.nostro.ledger.repository.AccountRepository;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {

  @Mock private AccountRepository accountRepository;

  @Captor private ArgumentCaptor<Account> captor;

  @InjectMocks private AccountService accountService;

  @Test
  void liabilityAccountHasCreditNormalSide() {
    CreateAccountRequest createAccountRequest = createAccountRequest().build();
    when(accountRepository.create(any(Account.class))).thenReturn(account().build());

    SaveAccountResult result = accountService.save(createAccountRequest);

    assertThat(result.response().getNormalSide()).isEqualTo("CREDIT");
  }

  @Test
  void assetAccountHasDebitNormalSide() {
    CreateAccountRequest createAccountRequest = createAccountRequest().type("ASSET").build();

    when(accountRepository.create(any(Account.class)))
        .thenReturn(account().accountType(ASSET).build());
    SaveAccountResult result = accountService.save(createAccountRequest);

    assertThat(result.response().getNormalSide()).isEqualTo("DEBIT");
  }

  @Test
  void newPlnAccountHasBalanceZeroWithTwoDecimals() {
    CreateAccountRequest createAccountRequest = createAccountRequest().build();

    when(accountRepository.create(any(Account.class))).thenReturn(account().balance(0).build());
    SaveAccountResult result = accountService.save(createAccountRequest);

    assertThat(result.response().getBalance().getValue()).isEqualTo("0.00");
  }

  @Test
  void allowNegativeIsFalseWhenNotSent() {
    CreateAccountRequest createAccountRequest = createAccountRequest().allowNegative(null).build();

    when(accountRepository.create(any(Account.class))).thenReturn(account().build());
    accountService.save(createAccountRequest);

    verify(accountRepository).create(captor.capture());
    assertThat(captor.getValue().isAllowNegative()).isFalse();
  }

  @Test
  void newAccountIsSaved() {
    CreateAccountRequest createAccountRequest = createAccountRequest().build();
    when(accountRepository.create(any(Account.class))).thenReturn(account().build());
    accountService.save(createAccountRequest);

    verify(accountRepository).create(captor.capture());
    Account savedAccount = captor.getValue();
    assertThat(savedAccount.getAccountId()).isNotNull();
    assertThat(savedAccount.getCreatedAt()).isNotNull();
  }

  @Test
  void sameRequestAgainReturnsExistingAccount() {
    CreateAccountRequest request = createAccountRequest().build();
    when(accountRepository.create(any(Account.class)))
        .thenThrow(new DuplicateKeyException("duplicate"));
    when(accountRepository.findByCode(DEFAULT_CODE)).thenReturn(Optional.of(account().build()));

    SaveAccountResult result = accountService.save(request);
    assertThat(result.created()).isFalse();
  }

  @Test
  void sameCodeWithDifferentTypeThrowsDiffers() {
    CreateAccountRequest request = createAccountRequest().build();
    when(accountRepository.create(any(Account.class)))
        .thenThrow(new DuplicateKeyException("duplicate"));

    when(accountRepository.findByCode(DEFAULT_CODE))
        .thenReturn(Optional.of(account().accountType(ASSET).build()));

    assertThatThrownBy(() -> accountService.save(request))
        .isInstanceOf(AccountCodeConflictException.class)
        .hasFieldOrPropertyWithValue("violations", List.of(TYPE_DIFFERS));
  }

  @Test
  void sameCodeWithDifferentCurrencyThrowsCurrencyDiffers() {
    CreateAccountRequest request = createAccountRequest().build();

    when(accountRepository.create(any(Account.class)))
        .thenThrow(new DuplicateKeyException("duplicate"));

    when(accountRepository.findByCode(DEFAULT_CODE))
        .thenReturn(Optional.of(account().currency(Currency.getInstance("EUR")).build()));

    assertThatThrownBy(() -> accountService.save(request))
        .isInstanceOf(AccountCodeConflictException.class)
        .hasFieldOrPropertyWithValue("violations", List.of(CURRENCY_DIFFERS));
  }

  @Test
  void sameCodeWithDifferentTypeAndCurrencyThrowsBothViolations() {
    CreateAccountRequest request = createAccountRequest().build();

    when(accountRepository.create(any(Account.class)))
        .thenThrow(new DuplicateKeyException("duplicate"));

    when(accountRepository.findByCode(DEFAULT_CODE))
        .thenReturn(
            Optional.of(
                account().accountType(EQUITY).currency(Currency.getInstance("USD")).build()));

    assertThatThrownBy(() -> accountService.save(request))
        .isInstanceOf(AccountCodeConflictException.class)
        .hasFieldOrPropertyWithValue("violations", List.of(TYPE_DIFFERS, CURRENCY_DIFFERS));
  }

  @Test
  void existingAccountIsReturnedWithZeroBalance() {
    when(accountRepository.findByCode(DEFAULT_CODE))
        .thenReturn(Optional.of(account().balance(0).build()));

    assertThat(accountService.getAccount(DEFAULT_CODE).balance().getValue()).isEqualTo("0.00");
  }

  @Test
  void unknownCodeThrowsAccountNotFound() {
    when(accountRepository.findByCode(DEFAULT_CODE)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> accountService.getAccount(DEFAULT_CODE))
        .isInstanceOf(AccountNotFoundException.class)
        .hasFieldOrPropertyWithValue("target", "account:" + DEFAULT_CODE);
  }
}
