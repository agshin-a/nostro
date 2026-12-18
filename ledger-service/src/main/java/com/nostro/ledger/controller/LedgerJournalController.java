package com.nostro.ledger.controller;

import static com.nostro.ledger.constants.api.ApiPaths.API_PATH;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(API_PATH)
@RequiredArgsConstructor
public class LedgerJournalController {
  @PostMapping("/journal-entries")
  ResponseEntity<Void> isValidIdempotencyKey(
      @RequestHeader("Idempotency-Key")
          @NotBlank(message = "{REQUIRED}")
          @Size(max = 100, message = "{TOO_LONG}")
          String idempotencyKey) {
    return ResponseEntity.noContent().build();
  }
}
