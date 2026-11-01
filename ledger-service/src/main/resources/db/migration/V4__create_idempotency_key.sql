CREATE TABLE idempotency_key (
  idempotency_key varchar PRIMARY KEY,
  request_content JSONB NOT NULL,
  first_answer JSONB NOT NULL
);
