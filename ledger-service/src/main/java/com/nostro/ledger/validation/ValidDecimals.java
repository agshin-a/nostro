package com.nostro.ledger.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DecimalsValidator.class)
@Target({ElementType.TYPE})
public @interface ValidDecimals {
  String message() default "{WRONG_DECIMALS}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
