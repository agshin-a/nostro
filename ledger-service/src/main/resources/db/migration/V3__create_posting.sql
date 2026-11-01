CREATE TABLE posting(
  posting_id UUID PRIMARY KEY,
  account_id UUID NOT NULL references account(account_id),
  journal_entry_id UUID NOT NULL references journal_entry(journal_entry_id),
  side varchar(1) NOT NULL,
  amount BIGINT NOT NULL
);
