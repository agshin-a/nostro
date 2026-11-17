package com.nostro.ledger.dto;

import com.nostro.ledger.model.enums.AccountType;
import com.nostro.ledger.validation.ValidCurrency;
import com.nostro.ledger.validation.ValidEnum;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record CreateAccountRequest(
    @NotBlank(message = "{REQUIRED}")
        @Pattern(message = "{INVALID_FORMAT}", regexp = "[A-Z0-9:_-]+")
        @Size(message = "{TOO_LONG}", max = 100)
        String code,
    @NotBlank(message = "{REQUIRED}") @ValidEnum(enumClass = AccountType.class) String type,
    @NotBlank(message = "{REQUIRED}") @Size(min = 3, max = 3) @ValidCurrency String currency,
    Boolean allowNegative) {

  private static final String CUSTOMER_PREFIX = "CUST:";

  @AssertTrue(message = "{INVALID_COMBINATION}")
  boolean isNegativeAllowedOnlyForBankAccount() {
    if (code == null) {
      return true;
    }
    boolean isCustomerAccount = code.startsWith(CUSTOMER_PREFIX);
    return !isCustomerAccount || !Boolean.TRUE.equals(allowNegative);
  }
}
