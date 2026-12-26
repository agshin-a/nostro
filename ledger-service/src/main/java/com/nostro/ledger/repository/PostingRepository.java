package com.nostro.ledger.repository;

import com.nostro.ledger.model.Posting;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PostingRepository {
  private final JdbcClient jdbcClient;

  public void create(Posting posting) {
    jdbcClient
        .sql(
            "INSERT INTO posting(posting_id,account_id,journal_entry_id,side,amount,balance_after,created_at)"
                + "VALUES (:posting_id, :account_id, :journal_entry_id, :side, :amount, :balance_after, :created_at)")
        .param("posting_id", posting.getPostingId())
        .param("account_id", posting.getAccountId())
        .param("journal_entry_id", posting.getJournalEntryId())
        .param("side", posting.getSide().name())
        .param("amount", posting.getAmount())
        .param("balance_after", posting.getBalanceAfter())
        .param("created_at", OffsetDateTime.ofInstant(posting.getCreatedAt(), ZoneOffset.UTC))
        .update();
  }
}
