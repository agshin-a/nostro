package com.nostro.ledger.repository;

import com.nostro.ledger.model.Account;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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

  public List<Account> findByCodesForUpdate(List<String> codes) {

    return jdbcClient
        .sql(
"""
        SELECT * FROM account
        WHERE code IN (:codes)
        ORDER BY code ASC
        FOR UPDATE
""")
        .param("codes", codes)
        .query(Account.class)
        .list();
  }

  public long updateBalance(UUID accountId, long balanceChange){
      return jdbcClient
          .sql("""
        UPDATE account
        SET balance = balance+ :balanceChange
        WHERE account_id = :accountId
        RETURNING balance
""")
          .param("accountId", accountId)
          .param("balanceChange",balanceChange)
          .query(Long.class)
          .single();
  }
}
