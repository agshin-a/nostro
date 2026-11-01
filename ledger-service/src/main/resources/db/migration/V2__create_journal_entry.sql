CREATE TABLE journal_entry
(
  journal_entry_id  UUID PRIMARY KEY,
  reversed_entry_id UUID references journal_entry(journal_entry_id),
  reason            varchar,
  business_type     varchar     NOT NULL,
  reference         varchar     NOT NULL,
  effective_date    date        NOT NULL,
  created_at        timestamptz NOT NULL,
  created_by        varchar     NOT NULL
);
