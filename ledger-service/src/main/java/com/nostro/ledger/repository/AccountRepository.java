package com.nostro.ledger.repository;

import com.nostro.ledger.model.Account;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AccountRepository {
  private final JdbcClient jdbcClient;

  public Account create(Account account) {
    return jdbcClient
        .sql(
            "INSERT INTO account(account_id, code, account_type, currency, allow_negative, balance, created_at, created_by)"
                + "VALUES (:account_id, :code, :account_type, :currency, :allow_negative, :balance, :created_at, :created_by)"
                + " RETURNING *")
        .param("account_id", account.getAccountId())
        .param("code", account.getCode())
        .param("account_type", account.getAccountType().name())
        .param("currency", account.getCurrency().getCurrencyCode())
        .param("allow_negative", account.isAllowNegative())
        .param("balance", account.getBalance())
        .param("created_at", OffsetDateTime.ofInstant(account.getCreatedAt(), ZoneOffset.UTC))
        .param("created_by", account.getCreatedBy())
        .query(Account.class)
        .single();
  }

  public Optional<Account> findByCode(String code) {
    return jdbcClient
        .sql("SELECT * FROM  account  where code = :code")
        .param("code", code)
        .query(Account.class)
        .optional();
  }
}
