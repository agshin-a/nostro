package com.nostro.ledger.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.hibernate.validator.constraintvalidation.HibernateConstraintValidatorContext;

public class ValidEnumValidator implements ConstraintValidator<ValidEnum, String> {
  private Class<? extends Enum<?>> enumClass;
  private String allowedValues;
  private List<String> excluded;

  @Override
  public void initialize(ValidEnum constraintAnnotation) {
    this.enumClass = constraintAnnotation.enumClass();
    this.excluded = List.of(constraintAnnotation.exclude());
    this.allowedValues =
        Arrays.stream(enumClass.getEnumConstants())
            .map(Enum::name)
            .filter(name -> !excluded.contains(name))
            .collect(Collectors.joining(", "));
  }

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null) {
      return true;
    }

    boolean valid =
        Arrays.stream(enumClass.getEnumConstants())
            .map(Enum::name)
            .filter(name -> !excluded.contains(name))
            .anyMatch(name -> name.equals(value));

    if (!valid) {
      HibernateConstraintValidatorContext hibernateContext =
          context.unwrap(HibernateConstraintValidatorContext.class);
      hibernateContext.addMessageParameter("values", allowedValues);
    }

    return valid;
  }
}
