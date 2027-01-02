package com.nostro.ledger.controller;

import static com.nostro.ledger.constants.api.ApiPaths.API_PATH;

import com.nostro.ledger.dto.JournalEntryRequest;
import com.nostro.ledger.service.JournalEntryPostingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(API_PATH)
@RequiredArgsConstructor
public class LedgerJournalController {

  private final JournalEntryPostingService postingService;

  @PostMapping("/journal-entries")
  ResponseEntity<Void> isValidIdempotencyKey(
      @RequestHeader("Idempotency-Key")
          @NotBlank(message = "{REQUIRED}")
          @Size(max = 100, message = "{TOO_LONG}")
          String idempotencyKey,
      @RequestBody @Valid JournalEntryRequest request) {
    postingService.postJournalEntry(request);
    return ResponseEntity.noContent().build();
  }
}
