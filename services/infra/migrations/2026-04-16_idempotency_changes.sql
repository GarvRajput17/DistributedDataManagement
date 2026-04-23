-- =============================================================
-- Idempotency schema updates for Saga hardening
-- Run each block while connected to the correct database.
-- =============================================================

-- =============================================================
-- 1) inventory_db
--    \c inventory_db
-- =============================================================

CREATE TABLE IF NOT EXISTS inventory_idempotency_records (
  id BIGSERIAL PRIMARY KEY,
  idempotency_key VARCHAR(200) NOT NULL UNIQUE,
  success BOOLEAN NOT NULL,
  message VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT NOW()
);


-- =============================================================
-- 2) payment_db
--    \c payment_db
-- =============================================================

ALTER TABLE payment_transactions
  ADD COLUMN IF NOT EXISTS operation_type VARCHAR(20);

ALTER TABLE payment_transactions
  ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(200);

-- Backfill existing rows before adding NOT NULL + UNIQUE constraints.
UPDATE payment_transactions
SET operation_type = CASE
  WHEN status = 'REFUNDED' THEN 'REFUND'
  ELSE 'CHARGE'
END
WHERE operation_type IS NULL;

UPDATE payment_transactions
SET idempotency_key = CASE
  WHEN operation_type = 'REFUND' THEN 'legacy-refund-' || order_id || '-' || id
  ELSE 'legacy-charge-' || order_id || '-' || id
END
WHERE idempotency_key IS NULL;

ALTER TABLE payment_transactions
  ALTER COLUMN operation_type SET NOT NULL;

ALTER TABLE payment_transactions
  ALTER COLUMN idempotency_key SET NOT NULL;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM pg_constraint
    WHERE conname = 'payment_transactions_idempotency_key_key'
  ) THEN
    ALTER TABLE payment_transactions
      ADD CONSTRAINT payment_transactions_idempotency_key_key UNIQUE (idempotency_key);
  END IF;
END $$;

