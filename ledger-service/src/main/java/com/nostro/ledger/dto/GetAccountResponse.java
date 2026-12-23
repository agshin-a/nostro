package com.nostro.ledger.dto;

import com.nostro.ledger.model.enums.AccountType;
import java.time.Instant;
import java.util.Currency;
import lombok.Builder;

@Builder
public record GetAccountResponse(
    String code,
    AccountType type,
    String normalSide,
    Currency currency,
    BalanceDto balance,
    Instant readAt) {}
