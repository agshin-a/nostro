ALTER TABLE posting

  ADD COLUMN balance_after  BIGINT NOT NULL,
  ADD COLUMN created_at     timestamptz NOT NULL,
  ADD COLUMN position       BIGINT GENERATED ALWAYS AS IDENTITY;

