-- =============================================================
-- Outbox claim/lease columns for multi-replica processing
-- Run each block while connected to the correct database.
-- =============================================================

-- Shared shape for each service DB's outbox_events table:
-- - IN_PROGRESS lease ownership to avoid duplicate pick-up
-- - retry metadata and backoff scheduling

-- =============================================================
-- 1) order_db
--    \c order_db
-- =============================================================
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS attempt_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP NOT NULL DEFAULT NOW();
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_by VARCHAR(200);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS last_error VARCHAR(1000);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT NOW();
CREATE INDEX IF NOT EXISTS idx_order_outbox_claim ON outbox_events (status, next_attempt_at, locked_until, id);

-- =============================================================
-- 2) inventory_db
--    \c inventory_db
-- =============================================================
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS attempt_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP NOT NULL DEFAULT NOW();
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_by VARCHAR(200);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS last_error VARCHAR(1000);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT NOW();
CREATE INDEX IF NOT EXISTS idx_inventory_outbox_claim ON outbox_events (status, next_attempt_at, locked_until, id);

-- =============================================================
-- 3) payment_db
--    \c payment_db
-- =============================================================
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS attempt_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP NOT NULL DEFAULT NOW();
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_by VARCHAR(200);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS last_error VARCHAR(1000);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT NOW();
CREATE INDEX IF NOT EXISTS idx_payment_outbox_claim ON outbox_events (status, next_attempt_at, locked_until, id);

-- =============================================================
-- 4) shipment_db
--    \c shipment_db
-- =============================================================
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS attempt_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP NOT NULL DEFAULT NOW();
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_by VARCHAR(200);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS last_error VARCHAR(1000);
ALTER TABLE outbox_events ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT NOW();
CREATE INDEX IF NOT EXISTS idx_shipment_outbox_claim ON outbox_events (status, next_attempt_at, locked_until, id);

