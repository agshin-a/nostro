package com.nostro.ledger.service;

import com.nostro.ledger.dto.AmountDto;
import com.nostro.ledger.dto.JournalEntryRequest;
import com.nostro.ledger.dto.PostingsDto;
import com.nostro.ledger.error.exceptions.DebitIsNotEqualToCreditException;
import com.nostro.ledger.model.enums.Side;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JournalEntryPostingService {

  public void postJournalEntry(JournalEntryRequest request) {

    List<String> currency =
        request.postings().stream()
            .map(PostingsDto::amount)
            .map(AmountDto::currency)
            .distinct()
            .toList();

    for (String cur : currency) {
      BigDecimal sumOfC =
          request.postings().stream()
              .filter(
                  postingsDto ->
                      Side.valueOf(postingsDto.side()).equals(Side.C)
                          && postingsDto.amount().currency().equals(cur))
              .map(PostingsDto::amount)
              .map(AmountDto::value)
              .map(value -> new BigDecimal(value))
              .reduce(BigDecimal.ZERO, BigDecimal::add);

      BigDecimal sumOfD =
          request.postings().stream()
              .filter(
                  postingsDto ->
                      Side.valueOf(postingsDto.side()).equals(Side.D)
                          && postingsDto.amount().currency().equals(cur))
              .map(PostingsDto::amount)
              .map(AmountDto::value)
              .map(value -> new BigDecimal(value))
              .reduce(BigDecimal.ZERO, BigDecimal::add);

      if (sumOfD.compareTo(sumOfC) != 0) {
        throw new DebitIsNotEqualToCreditException("currency:" + cur);
      }
    }
  }
}
