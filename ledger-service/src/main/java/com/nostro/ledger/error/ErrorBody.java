package com.nostro.ledger.error;

import java.util.Collections;
import java.util.List;
import lombok.Builder;

@Builder
public record ErrorBody(
    String status, ErrorCode code, Category category, String message, List<ErrorDetail> details) {

  public ErrorBody {
    if (details == null) {
      details = Collections.emptyList();
    }
  }
}
