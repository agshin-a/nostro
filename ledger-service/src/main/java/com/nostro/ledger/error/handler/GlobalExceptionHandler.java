package com.nostro.ledger.error.handler;

import static com.nostro.ledger.error.violations.Violations.ACCOUNT_NOT_FOUND;
import static com.nostro.ledger.error.violations.Violations.REQUIRED;
import static com.nostro.ledger.error.violations.Violations.TOO_LONG;

import com.nostro.ledger.error.ErrorBody;
import com.nostro.ledger.error.ErrorCode;
import com.nostro.ledger.error.ErrorDetail;
import com.nostro.ledger.error.ErrorResponse;
import com.nostro.ledger.error.exceptions.AccountCodeConflictException;
import com.nostro.ledger.error.exceptions.AccountNotFoundException;
import jakarta.validation.ConstraintViolation;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@ControllerAdvice
public class GlobalExceptionHandler {

  private static final List<String> VIOLATION_PRIORITY =
      List.of("REQUIRED", "TOO_LONG", "INVALID_FORMAT");

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgument(MethodArgumentNotValidException ex) {
    Map<String, List<FieldError>> fieldErrors;
    ErrorCode errorCode = ErrorCode.NOS1000;
    if (ex.getFieldErrors().stream()
        .anyMatch(err -> Objects.equals(err.getCode(), "ValidCurrency"))) {
      errorCode = ErrorCode.LDG1001;
    }
    fieldErrors =
        ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.groupingBy(FieldError::getField));
    return ResponseEntity.status(errorCode.getStatus())
        .body(
            ErrorResponse.builder()
                .traceId("placeholder")
                .timestamp(Instant.now())
                .error(
                    ErrorBody.builder()
                        .status(String.valueOf(errorCode.getStatus()))
                        .code(errorCode)
                        .category(errorCode.getCategory())
                        .details(
                            fieldErrors.values().stream()
                                .map(this::bestError)
                                .map(
                                    err ->
                                        new ErrorDetail(
                                            "body:" + err.getField(),
                                            violationOf(err),
                                            err.getDefaultMessage()))
                                .toList())
                        .build())
                .build());
  }

  private String violationOf(FieldError err) {
    return err.unwrap(ConstraintViolation.class)
        .getMessageTemplate()
        .replace("{", "")
        .replace("}", "");
  }

  private FieldError bestError(List<FieldError> pile) {
    int bestNumber = Integer.MAX_VALUE;
    FieldError best = null;
    for (FieldError err : pile) {
      int number = VIOLATION_PRIORITY.indexOf(violationOf(err));
      if (bestNumber > number) {
        bestNumber = number;
        best = err;
      }
    }
    return best;
  }

  @ExceptionHandler(AccountCodeConflictException.class)
  public ResponseEntity<ErrorResponse> handleAccountCodeConflict(AccountCodeConflictException ex) {
    ErrorCode errorCode = ErrorCode.LDG2003;
    return ResponseEntity.status(errorCode.getStatus())
        .body(
            ErrorResponse.builder()
                .traceId("dummy")
                .timestamp(Instant.now())
                .error(
                    ErrorBody.builder()
                        .status(String.valueOf(errorCode.getStatus()))
                        .code(errorCode)
                        .category(errorCode.getCategory())
                        .details(
                            ex.getViolations().stream()
                                .map(
                                    word ->
                                        new ErrorDetail(
                                            ex.getTarget(),
                                            word,
                                            ResourceBundle.getBundle("ValidationMessages")
                                                .getString(word)))
                                .toList())
                        .build())
                .build());
  }

  @ExceptionHandler(AccountNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleAccountNotFound(AccountNotFoundException ex) {
    ErrorCode errorCode = ErrorCode.LDG3001;

    return ResponseEntity.status(errorCode.getStatus())
        .body(
            ErrorResponse.builder()
                .traceId("placeholder")
                .timestamp(Instant.now())
                .error(
                    ErrorBody.builder()
                        .status(String.valueOf(errorCode.getStatus()))
                        .code(errorCode)
                        .category(errorCode.getCategory())
                        .details(
                            List.of(
                                new ErrorDetail(
                                    ex.getTarget(),
                                    ACCOUNT_NOT_FOUND,
                                    ResourceBundle.getBundle("ValidationMessages")
                                        .getString(ACCOUNT_NOT_FOUND))))
                        .build())
                .build());
  }

  @ExceptionHandler(MissingRequestHeaderException.class)
  public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException ex) {
    ErrorCode errorCode = ErrorCode.NOS1000;

    return ResponseEntity.status(errorCode.getStatus())
        .body(
            ErrorResponse.builder()
                .traceId("placeholder")
                .timestamp(Instant.now())
                .error(
                    ErrorBody.builder()
                        .status(String.valueOf(errorCode.getStatus()))
                        .code(errorCode)
                        .category(errorCode.getCategory())
                        .details(
                            List.of(
                                new ErrorDetail(
                                    "header:" + ex.getHeaderName(),
                                    "REQUIRED",
                                    "A value is required")))
                        .build())
                .build());
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ErrorResponse> handleMethodValidations(
      HandlerMethodValidationException ex) {

    ErrorCode errorCode = ErrorCode.NOS1000;
    List<ErrorDetail> details = new ArrayList<>();

    for (ParameterValidationResult result : ex.getParameterValidationResults()) {
      RequestHeader header =
          result.getMethodParameter().getParameterAnnotation(RequestHeader.class);

      if (Objects.isNull(header)) {
        continue;
      }

      String headerName = header.value();

      for (MessageSourceResolvable error : result.getResolvableErrors()) {
        List<String> codes = Arrays.asList(Objects.requireNonNull(error.getCodes()));

        if (codes.contains("NotBlank")) {
          details.add(
              new ErrorDetail("header:" + headerName, REQUIRED, error.getDefaultMessage()));
        } else if (codes.contains("Size")) {
          details.add(new ErrorDetail("header:" + headerName, TOO_LONG, error.getDefaultMessage()));
        }
      }
    }

    return ResponseEntity.status(errorCode.getStatus())
        .body(
            ErrorResponse.builder()
                .traceId("placeholder")
                .timestamp(Instant.now())
                .error(
                    ErrorBody.builder()
                        .status(String.valueOf(errorCode.getStatus()))
                        .code(errorCode)
                        .category(errorCode.getCategory())
                        .details(details)
                        .build())
                .build());
  }
}
