package com.nostro.ledger.error;

import java.time.Instant;
import lombok.Builder;

@Builder
public record ErrorResponse(String traceId, Instant timestamp, ErrorBody error) {}
