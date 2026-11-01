package com.nostro.ledger.model;

import com.nostro.ledger.model.enums.Side;
import java.util.UUID;

public class Posting {
  private UUID postingId;
  private UUID accountId;
  private UUID journalEntryId;
  private Side side;
  private long amount;
}
