ALTER TABLE person ADD COLUMN IF NOT EXISTS password_hash VARCHAR(100);
CREATE UNIQUE INDEX IF NOT EXISTS uq_person_email_ci ON person (lower(email));
