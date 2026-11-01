CREATE TABLE account
(
  account_id     UUID PRIMARY KEY,
  code           varchar     NOT NULL UNIQUE,
  account_type   varchar     NOT NULL,
  currency       varchar(3)  NOT NULL,
  allow_negative BOOLEAN     NOT NULL,
  balance        BIGINT      NOT NULL,
  created_at     timestamptz NOT NULL,
  created_by     varchar     NOT NULL
);
