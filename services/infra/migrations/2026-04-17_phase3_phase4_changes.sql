-- =============================================================
-- Phase 3 + Phase 4 schema updates
-- Run each block while connected to the correct database.
-- =============================================================

-- =============================================================
-- 1) order_db
--    \c order_db
-- =============================================================

-- BigDecimal migration for order totals and unit prices.
ALTER TABLE orders
  ALTER COLUMN order_total TYPE NUMERIC(19,2) USING order_total::numeric(19,2);

ALTER TABLE order_items
  ALTER COLUMN unit_price_ TYPE NUMERIC(19,2) USING unit_price_::numeric(19,2);

-- Optimistic lock version for order aggregate.
ALTER TABLE orders
  ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- Outbox table for durable event publishing.
CREATE TABLE IF NOT EXISTS outbox_events (
  id BIGSERIAL PRIMARY KEY,
  aggregate_type VARCHAR(50) NOT NULL,
  aggregate_id BIGINT NOT NULL,
  event_type VARCHAR(100) NOT NULL,
  payload VARCHAR(2000) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  published_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_outbox_events_status_id
  ON outbox_events (status, id);


-- =============================================================
-- 2) payment_db
--    \c payment_db
-- =============================================================

-- BigDecimal migration for payment amounts.
ALTER TABLE payment_transactions
  ALTER COLUMN amount_ TYPE NUMERIC(19,2) USING amount_::numeric(19,2);

