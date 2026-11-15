package com.nostro.ledger.service;

import static com.nostro.ledger.support.TestData.createAccountRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.nostro.ledger.dto.AccountResponse;
import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.model.Account;
import com.nostro.ledger.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {

  @Mock private AccountRepository accountRepository;

  @Captor private ArgumentCaptor<Account> captor;

  @InjectMocks private AccountService accountService;

  @Test
  void liabilityAccountHasCreditNormalSide() {
    CreateAccountRequest createAccountRequest = createAccountRequest().build();
    AccountResponse response = accountService.save(createAccountRequest);

    assertThat(response.getNormalSide()).isEqualTo("CREDIT");
  }

  @Test
  void assetAccountHasDebitNormalSide() {
    CreateAccountRequest createAccountRequest = createAccountRequest().type("ASSET").build();
    AccountResponse response = accountService.save(createAccountRequest);

    assertThat(response.getNormalSide()).isEqualTo("DEBIT");
  }

  @Test
  void newPlnAccountHasBalanceZeroWithTwoDecimals() {
    CreateAccountRequest createAccountRequest = createAccountRequest().build();
    AccountResponse response = accountService.save(createAccountRequest);

    assertThat(response.getBalance().getValue()).isEqualTo("0.00");
  }

  @Test
  void allowNegativeIsFalseWhenNotSent() {
    CreateAccountRequest createAccountRequest = createAccountRequest().allowNegative(null).build();
    AccountResponse response = accountService.save(createAccountRequest);

    assertThat(response.isAllowNegative()).isFalse();
  }

  @Test
  void newAccountIsSaved() {
    CreateAccountRequest createAccountRequest = createAccountRequest().build();
    accountService.save(createAccountRequest);

    verify(accountRepository).create(captor.capture());
    Account savedAccount = captor.getValue();
    assertThat(savedAccount.getAccountId()).isNotNull();
    assertThat(savedAccount.getCreatedAt()).isNotNull();
  }
}
