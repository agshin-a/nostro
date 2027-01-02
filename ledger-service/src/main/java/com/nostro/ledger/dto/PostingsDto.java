package com.nostro.ledger.dto;

import com.nostro.ledger.model.enums.Side;
import com.nostro.ledger.validation.ValidEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record PostingsDto(
    @NotBlank String account,
    @NotBlank @Valid @ValidEnum(enumClass = Side.class) String side,
    @NotNull @Valid AmountDto amount) {}
