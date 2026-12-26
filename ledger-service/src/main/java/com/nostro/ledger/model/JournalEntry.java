package com.nostro.ledger.model;

import com.nostro.ledger.model.enums.BusinessType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class JournalEntry {
  private UUID journalEntryId;
  private UUID reversedEntryId;
  private String reason;
  private BusinessType businessType;
  private String reference;
  private LocalDate effectiveDate;
  private Instant createdAt;
  private String createdBy;
}
