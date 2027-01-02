package com.nostro.ledger.dto;

import com.nostro.ledger.validation.ValidCurrency;
import com.nostro.ledger.validation.ValidDecimals;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

@ValidDecimals
@Builder
public record AmountDto(
    @NotBlank @Positive(message = "{OUT_OF_RANGE}") String value,
    @NotBlank @ValidCurrency(message = "{UNKNOWN_VALUE}") String currency) {}
