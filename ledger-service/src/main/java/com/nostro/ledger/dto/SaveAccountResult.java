package com.nostro.ledger.dto;

import lombok.Builder;

@Builder
public record SaveAccountResult(AccountResponse response, boolean created) {}
