package com.nostro.ledger.error.handler;

import com.nostro.ledger.error.ErrorBody;
import com.nostro.ledger.error.ErrorCode;
import com.nostro.ledger.error.ErrorDetail;
import com.nostro.ledger.error.ErrorResponse;
import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgument(MethodArgumentNotValidException ex) {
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
                        .message("place holder")
                        .details(
                            ex.getBindingResult().getFieldErrors().stream()
                                .map(
                                    err ->
                                        new ErrorDetail(
                                            "body:" + err.getField(),
                                            err.getCode(),
                                            err.getDefaultMessage()))
                                .toList())
                        .build())
                .build());
  }
}
