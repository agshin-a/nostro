package com.nostro.ledger.repository;

import com.nostro.ledger.model.JournalEntry;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JournalEntryRepository {

  private final JdbcClient jdbcClient;

  public void create(JournalEntry journalEntry) {
    jdbcClient
        .sql(
            "INSERT INTO journal_entry(journal_entry_id,business_type,"
                + "reference,effective_date,created_at,created_by)"
                + "VALUES (:journal_entry_id, :business_type, "
                + ":reference, :effective_date, :created_at, :created_by)")
        .param("journal_entry_id", journalEntry.getJournalEntryId())
        .param("business_type", journalEntry.getBusinessType().name())
        .param("reference", journalEntry.getReference())
        .param("effective_date", journalEntry.getEffectiveDate())
        .param("created_at", OffsetDateTime.ofInstant(journalEntry.getCreatedAt(), ZoneOffset.UTC))
        .param("created_by", journalEntry.getCreatedBy())
        .update();
  }
}
