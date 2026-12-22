package com.nostro.ledger.service;

import static com.nostro.ledger.support.TestData.journalEntryRequest;
import static com.nostro.ledger.support.TestData.posting;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nostro.ledger.error.exceptions.DebitIsNotEqualToCreditException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class JournalEntryPostingServiceTest {

  @InjectMocks private JournalEntryPostingService service;

  @Test
  public void debitIsEqualToCredit() {
    assertThatCode(() -> service.postJournalEntry(journalEntryRequest().build()))
        .doesNotThrowAnyException();
  }

  @Test
  public void debitIsNotEqualToCredit() {
    assertThatThrownBy(
            () ->
                service.postJournalEntry(
                    journalEntryRequest()
                        .postings(
                            List.of(posting("D", "21.00", "EUR"), posting("C", "20.00", "EUR")))
                        .build()))
        .isInstanceOf(DebitIsNotEqualToCreditException.class)
        .hasFieldOrPropertyWithValue("target", "currency:EUR");
  }

  @Test
  public void differentCurrenciesThrowDebitNotEqualCredit() {
    assertThatThrownBy(
            () ->
                service.postJournalEntry(
                    journalEntryRequest()
                        .postings(
                            List.of(posting("D", "21.00", "PLN"), posting("C", "21.00", "EUR")))
                        .build()))
        .isInstanceOf(DebitIsNotEqualToCreditException.class)
        .hasFieldOrPropertyWithValue("target", "currency:PLN");
  }
}
