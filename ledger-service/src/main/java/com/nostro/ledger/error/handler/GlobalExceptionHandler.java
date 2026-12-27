package com.nostro.ledger.error.handler;

import static com.nostro.ledger.error.violations.Violations.*;
import static com.nostro.ledger.error.violations.Violations.ACCOUNT_NOT_FOUND;
import static com.nostro.ledger.error.violations.Violations.REQUIRED;
import static com.nostro.ledger.error.violations.Violations.TOO_LONG;

import com.nostro.ledger.error.ErrorBody;
import com.nostro.ledger.error.ErrorCode;
import com.nostro.ledger.error.ErrorDetail;
import com.nostro.ledger.error.ErrorResponse;
import com.nostro.ledger.error.exceptions.AccountCodeConflictException;
import com.nostro.ledger.error.exceptions.AccountNotFoundException;
import com.nostro.ledger.error.exceptions.DebitIsNotEqualToCreditException;
import jakarta.validation.ConstraintViolation;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

@Slf4j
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

    List<ErrorDetail> details =
        fieldErrors.values().stream()
            .map(this::bestError)
            .map(
                err ->
                    new ErrorDetail(
                        "body:" + err.getField(), violationOf(err), err.getDefaultMessage()))
            .toList();
    return errorAnswer(errorCode, details);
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
    List<ErrorDetail> details =
        ex.getViolations().stream()
            .map(
                word ->
                    new ErrorDetail(
                        ex.getTarget(),
                        word,
                        ResourceBundle.getBundle("ValidationMessages").getString(word)))
            .toList();
    return errorAnswer(errorCode, details);
  }

  @ExceptionHandler(AccountNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleAccountNotFound(AccountNotFoundException ex) {
    ErrorCode errorCode = ErrorCode.LDG3001;
    List<ErrorDetail> details =
        List.of(
            new ErrorDetail(
                ex.getTarget(),
                ACCOUNT_NOT_FOUND,
                ResourceBundle.getBundle("ValidationMessages").getString(ACCOUNT_NOT_FOUND)));
    return errorAnswer(errorCode, details);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleBrokenJson(HttpMessageNotReadableException ex) {
    List<ErrorDetail> details = new ArrayList<>();
    ErrorCode errorCode = ErrorCode.NOS1001;
    if (ex.getCause() instanceof MismatchedInputException mismatch) {
      details =
          List.of(
              new ErrorDetail(
                  "body:"
                      + mismatch.getPath().stream()
                          .map(JacksonException.Reference::getPropertyName)
                          .collect(Collectors.joining(".")),
                  WRONG_TYPE,
                  ResourceBundle.getBundle("ValidationMessages").getString(WRONG_TYPE)));
      return errorAnswer(errorCode, details);
    }

    details =
        List.of(
            new ErrorDetail(
                "body",
                UNREADABLE,
                ResourceBundle.getBundle("ValidationMessages").getString(UNREADABLE)));
    return errorAnswer(errorCode, details);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleWrongHttpMethod(
      HttpRequestMethodNotSupportedException ex) {
    ErrorCode errorCode = ErrorCode.NOS1002;
    ResponseEntity<ErrorResponse> answer = errorAnswer(errorCode, Collections.emptyList());
    return ResponseEntity.status(errorCode.getStatus())
        .allow(Objects.requireNonNull(ex.getSupportedHttpMethods()).toArray(new HttpMethod[0]))
        .body(answer.getBody());
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleNotSupportedMedia(
      HttpMediaTypeNotSupportedException ex) {
    ErrorCode errorCode = ErrorCode.NOS1003;
    return errorAnswer(errorCode, Collections.emptyList());
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
    ErrorCode errorCode = ErrorCode.NOS3001;
    return errorAnswer(errorCode, Collections.emptyList());
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpectedSystemFailure(Exception ex) {
    log.error("Unexpected failure", ex);
    ErrorCode errorCode = ErrorCode.NOS4001;
    return errorAnswer(errorCode, Collections.emptyList());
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
      if (result instanceof ParameterErrors errors) {
        List<FieldError> fieldErrors = errors.getFieldErrors();

        if (fieldErrors.stream().anyMatch(e -> Objects.equals(e.getCode(), "ValidCurrency"))) {
          errorCode = ErrorCode.LDG1001;
        }

        Map<String, List<FieldError>> pilesByField =
            fieldErrors.stream().collect(Collectors.groupingBy(FieldError::getField));

        for (List<FieldError> pile : pilesByField.values()) {
          FieldError best = bestError(pile);

          details.add(
              new ErrorDetail(
                  "body:" + best.getField(), violationOf(best), best.getDefaultMessage()));
        }
        continue;
      }

      RequestHeader header =
          result.getMethodParameter().getParameterAnnotation(RequestHeader.class);

      if (Objects.isNull(header)) {
        continue;
      }

      String headerName = header.value();

      for (MessageSourceResolvable error : result.getResolvableErrors()) {
        List<String> codes = Arrays.asList(Objects.requireNonNull(error.getCodes()));

        if (codes.contains("NotBlank")) {
          details.add(new ErrorDetail("header:" + headerName, REQUIRED, error.getDefaultMessage()));
        } else if (codes.contains("Size")) {
          details.add(new ErrorDetail("header:" + headerName, TOO_LONG, error.getDefaultMessage()));
        }
      }
    }

    return errorAnswer(errorCode, details);
  }

  @ExceptionHandler(DebitIsNotEqualToCreditException.class)
  public ResponseEntity<ErrorResponse> handleDebitIsNotEqualToCredit(
      DebitIsNotEqualToCreditException ex) {
    ErrorCode errorCode = ErrorCode.LDG1002;
    List<ErrorDetail> details =
        List.of(
            new ErrorDetail(
                ex.getTarget(),
                DEBIT_NOT_EQUAL_CREDIT,
                ResourceBundle.getBundle("ValidationMessages").getString(DEBIT_NOT_EQUAL_CREDIT)));
    return errorAnswer(errorCode, details);
  }

  private ResponseEntity<ErrorResponse> errorAnswer(
      ErrorCode errorCode, List<ErrorDetail> details) {
    return ResponseEntity.status(errorCode.getStatus())
        .body(
            ErrorResponse.builder()
                .traceId("placeHolder")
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
