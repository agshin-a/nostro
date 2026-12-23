package com.nostro.ledger.dto;

import com.nostro.ledger.model.enums.BusinessType;
import com.nostro.ledger.validation.ValidEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

@Builder
public record JournalEntryRequest(
    @NotBlank @ValidEnum(enumClass = BusinessType.class, exclude = "REVERSAL") String businessType,
    @NotBlank String reference,
    @PastOrPresent(message = "{NOT_IN_FUTURE}") LocalDate effectiveDate,
    @NotNull @Valid @Size(min = 2, message = "{TOO_FEW}") List<PostingsDto> postings) {}
