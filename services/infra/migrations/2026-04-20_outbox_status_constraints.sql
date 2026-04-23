-- =============================================================
-- Outbox schema hardening for distributed processing semantics
-- Run each block while connected to the correct database.
-- =============================================================

-- This migration enforces valid status values and sane defaults
-- across outbox tables in all service databases.

-- Allowed statuses in current code:
-- PENDING, IN_PROGRESS, FAILED, PUBLISHED

-- =============================================================
-- 1) order_db
--    \c order_db
-- =============================================================
ALTER TABLE outbox_events
  ALTER COLUMN status SET DEFAULT 'PENDING';

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'chk_order_outbox_status'
  ) THEN
    ALTER TABLE outbox_events
      ADD CONSTRAINT chk_order_outbox_status
      CHECK (status IN ('PENDING', 'IN_PROGRESS', 'FAILED', 'PUBLISHED'))
      NOT VALID;
  END IF;
END $$;

ALTER TABLE outbox_events VALIDATE CONSTRAINT chk_order_outbox_status;

UPDATE outbox_events
SET next_attempt_at = created_at
WHERE next_attempt_at IS NULL;

UPDATE outbox_events
SET updated_at = created_at
WHERE updated_at IS NULL;

-- =============================================================
-- 2) inventory_db
--    \c inventory_db
-- =============================================================
ALTER TABLE outbox_events
  ALTER COLUMN status SET DEFAULT 'PENDING';

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'chk_inventory_outbox_status'
  ) THEN
    ALTER TABLE outbox_events
      ADD CONSTRAINT chk_inventory_outbox_status
      CHECK (status IN ('PENDING', 'IN_PROGRESS', 'FAILED', 'PUBLISHED'))
      NOT VALID;
  END IF;
END $$;

ALTER TABLE outbox_events VALIDATE CONSTRAINT chk_inventory_outbox_status;

UPDATE outbox_events
SET next_attempt_at = created_at
WHERE next_attempt_at IS NULL;

UPDATE outbox_events
SET updated_at = created_at
WHERE updated_at IS NULL;

-- =============================================================
-- 3) payment_db
--    \c payment_db
-- =============================================================
ALTER TABLE outbox_events
  ALTER COLUMN status SET DEFAULT 'PENDING';

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'chk_payment_outbox_status'
  ) THEN
    ALTER TABLE outbox_events
      ADD CONSTRAINT chk_payment_outbox_status
      CHECK (status IN ('PENDING', 'IN_PROGRESS', 'FAILED', 'PUBLISHED'))
      NOT VALID;
  END IF;
END $$;

ALTER TABLE outbox_events VALIDATE CONSTRAINT chk_payment_outbox_status;

UPDATE outbox_events
SET next_attempt_at = created_at
WHERE next_attempt_at IS NULL;

UPDATE outbox_events
SET updated_at = created_at
WHERE updated_at IS NULL;

-- =============================================================
-- 4) shipment_db
--    \c shipment_db
-- =============================================================
ALTER TABLE outbox_events
  ALTER COLUMN status SET DEFAULT 'PENDING';

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'chk_shipment_outbox_status'
  ) THEN
    ALTER TABLE outbox_events
      ADD CONSTRAINT chk_shipment_outbox_status
      CHECK (status IN ('PENDING', 'IN_PROGRESS', 'FAILED', 'PUBLISHED'))
      NOT VALID;
  END IF;
END $$;

ALTER TABLE outbox_events VALIDATE CONSTRAINT chk_shipment_outbox_status;

UPDATE outbox_events
SET next_attempt_at = created_at
WHERE next_attempt_at IS NULL;

UPDATE outbox_events
SET updated_at = created_at
WHERE updated_at IS NULL;

