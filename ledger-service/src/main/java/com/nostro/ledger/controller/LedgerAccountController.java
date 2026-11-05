package com.nostro.ledger.controller;

import static com.nostro.ledger.constants.api.ApiPaths.API_PATH;

import com.nostro.ledger.dto.CreateAccountRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(API_PATH)
public class LedgerAccountController {
  @PostMapping("/accounts")
  ResponseEntity<?> createAccount(@RequestBody @Valid CreateAccountRequest accountRequest) {
    return ResponseEntity.status(HttpStatus.CREATED).build();
  }
}
