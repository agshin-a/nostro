package com.nostro.ledger.controller;

import static com.nostro.ledger.constants.api.ApiPaths.API_PATH;

import com.nostro.ledger.dto.AccountResponse;
import com.nostro.ledger.dto.CreateAccountRequest;
import com.nostro.ledger.dto.SaveAccountResult;
import com.nostro.ledger.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(API_PATH)
@RequiredArgsConstructor
public class LedgerAccountController {
  private final AccountService accountService;

  @PostMapping("/accounts")
  ResponseEntity<AccountResponse> createAccount(
      @RequestBody @Valid CreateAccountRequest accountRequest) {
    SaveAccountResult result = accountService.save(accountRequest);
    return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
        .body(result.response());
  }
}
