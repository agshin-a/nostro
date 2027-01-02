package com.nostro.ledger.model;

import com.nostro.ledger.model.enums.Side;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Posting {
  private UUID postingId;
  private UUID accountId;
  private UUID journalEntryId;
  private Side side;
  private long amount;
  private long balanceAfter;
  private Instant createdAt;
}
