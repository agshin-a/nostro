package com.nostro.ledger.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record CreateAccountRequest(
    @NotBlank String code,
    @NotBlank String type,
    @NotBlank String currency,
    Boolean allowNegative) {}
