-- =============================================================
--  MICROSERVICE SEED DATA
--  Run each block while connected to the correct database.
--  Order: order_db → inventory_db → payment_db → shipment_db
-- =============================================================


-- =============================================================
-- 1.  order_db
--     \c order_db
-- =============================================================

-- ── customers ────────────────────────────────────────────────
INSERT INTO customers (full_name, email, created_at) VALUES
  ('Garv Rajput',      'garv@example.com',    NOW() - INTERVAL '30 days'),
  ('Ananya Sharma',    'ananya@example.com',  NOW() - INTERVAL '25 days'),
  ('Rohan Mehta',      'rohan@example.com',   NOW() - INTERVAL '20 days'),
  ('Priya Singh',      'priya@example.com',   NOW() - INTERVAL '15 days'),
  ('Arjun Kapoor',     'arjun@example.com',   NOW() - INTERVAL '10 days'),
  ('Nisha Verma',      'nisha@example.com',   NOW() - INTERVAL '5 days')
ON CONFLICT (email) DO NOTHING;

-- ── orders ───────────────────────────────────────────────────
-- Status matrix:
--   order 1  → fully successful saga (PAID / PAID / ACCEPTED)
--   order 2  → fully successful saga (PAID / PAID / IN_PROGRESS)
--   order 3  → fully successful saga (PAID / PAID / SHIPPED)
--   order 4  → fully successful saga (PAID / PAID / DELIVERED)
--   order 5  → payment failed, saga compensated (CANCELLED / CANCELLED)
--   order 6  → stock reservation failed (CANCELLED / CANCELLED)
--   order 7  → shipment creation failed, refunded (CANCELLED / CANCELLED)
--   order 8  → placed, stock reserved, payment pending (in-flight saga)

INSERT INTO orders
  (customer_id, status, order_total, created_at, process_status, track_order_status)
VALUES
  (1, 'PAID',      15000, NOW() - INTERVAL '20 days', 'PAID',            'ACCEPTED'),
  (2, 'PAID',      8500,  NOW() - INTERVAL '18 days', 'PAID',            'IN_PROGRESS'),
  (3, 'PAID',      22000, NOW() - INTERVAL '15 days', 'PAID',            'SHIPPED'),
  (4, 'PAID',      3200,  NOW() - INTERVAL '10 days', 'PAID',            'DELIVERED'),
  (5, 'CANCELLED', 45000, NOW() - INTERVAL '8 days',  'CANCELLED',       'ACCEPTED'),
  (6, 'CANCELLED', 12000, NOW() - INTERVAL '6 days',  'CANCELLED',       'ACCEPTED'),
  (7, 'CANCELLED', 9900,  NOW() - INTERVAL '3 days',  'CANCELLED',       'ACCEPTED'),
  (8, 'PLACED',    5500,  NOW() - INTERVAL '1 hour',  'PAYMENT_PENDING', 'ACCEPTED')
ON CONFLICT DO NOTHING;

-- ── order_items ───────────────────────────────────────────────
-- order 1 — 2 items
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (1, 101, 'Mechanical Keyboard',  1, 8000),
  (1, 102, 'USB-C Hub',            1, 7000);

-- order 2 — 1 item
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (2, 103, 'Noise Cancelling Headphones', 1, 8500);

-- order 3 — 3 items
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (3, 104, 'Laptop Stand',   1, 4500),
  (3, 105, 'HDMI Cable',     2, 1200),
  (3, 106, 'Webcam HD',      1, 15100);

-- order 4 — 1 item
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (4, 107, 'Mouse Pad XL',  2, 1600);

-- order 5 — cancelled (payment failed, >200000 cents threshold)
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (5, 108, 'Gaming Monitor', 1, 45000);

-- order 6 — cancelled (stock reservation failed)
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (6, 109, 'RTX 4090 GPU', 1, 12000);

-- order 7 — cancelled (shipment creation failed)
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (7, 110, 'Wireless Charger', 2, 4950);

-- order 8 — in-flight saga (payment_pending)
INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price_) VALUES
  (8, 111, 'Smart Watch', 1, 5500);


-- =============================================================
-- 2.  inventory_db
--     \c inventory_db
-- =============================================================

-- product_id is the PK — matches what order_items references.
-- available_qty reflects post-reservation state for paid orders.
INSERT INTO inventory_stock (product_id, available_qty, updated_at) VALUES
  (101, 45,  NOW() - INTERVAL '20 days'),   -- Mechanical Keyboard  (1 sold)
  (102, 28,  NOW() - INTERVAL '20 days'),   -- USB-C Hub            (1 sold)
  (103, 62,  NOW() - INTERVAL '18 days'),   -- Headphones           (1 sold)
  (104, 30,  NOW() - INTERVAL '15 days'),   -- Laptop Stand         (1 sold)
  (105, 94,  NOW() - INTERVAL '15 days'),   -- HDMI Cable           (2 sold)
  (106, 11,  NOW() - INTERVAL '15 days'),   -- Webcam HD            (1 sold)
  (107, 73,  NOW() - INTERVAL '10 days'),   -- Mouse Pad XL         (2 sold)
  (108, 5,   NOW() - INTERVAL '8 days'),    -- Gaming Monitor       (released — order cancelled)
  (109, 0,   NOW() - INTERVAL '6 days'),    -- RTX 4090 GPU         (out of stock — reservation failed)
  (110, 18,  NOW() - INTERVAL '3 days'),    -- Wireless Charger     (released — shipment failed)
  (111, 22,  NOW() - INTERVAL '1 hour')     -- Smart Watch          (1 reserved — order in-flight)
ON CONFLICT (product_id) DO UPDATE
  SET available_qty = EXCLUDED.available_qty,
      updated_at    = EXCLUDED.updated_at;


-- =============================================================
-- 3.  payment_db
--     \c payment_db
-- =============================================================

-- seed bank accounts
INSERT INTO bank_accounts (customer_id, balance, created_at, version) VALUES
  (1, 50000.00, NOW(), 0),
  (2, 50000.00, NOW(), 0),
  (3, 50000.00, NOW(), 0),
  (4, 50000.00, NOW(), 0),
  (5, 10000.00, NOW(), 0),  -- Order 5 is 45000, so it will fail
  (6, 50000.00, NOW(), 0),
  (7, 50000.00, NOW(), 0),
  (8, 50000.00, NOW(), 0)
ON CONFLICT DO NOTHING;

-- order 1–4: successful charges
-- order 5: failed charge (amount > 200000 cents threshold in PaymentApplicationService)
-- order 7: successful charge followed by a refund (shipment failed)
-- order 8: no payment record yet (saga still at PAYMENT_PENDING)

INSERT INTO payment_transactions (order_id, amount_, status, provider_ref, created_at) VALUES
  (1, 15000, 'SUCCESS', 'SIM-OK-001', NOW() - INTERVAL '20 days'),
  (2, 8500,  'SUCCESS', 'SIM-OK-002', NOW() - INTERVAL '18 days'),
  (3, 22000, 'SUCCESS', 'SIM-OK-003', NOW() - INTERVAL '15 days'),
  (4, 3200,  'SUCCESS', 'SIM-OK-004', NOW() - INTERVAL '10 days'),
  (5, 45000, 'FAILED',  'SIM-FAILED-005', NOW() - INTERVAL '8 days'),
  -- order 7: charged then refunded (2 rows — shows refund history)
  (7, 9900,  'SUCCESS', 'SIM-OK-007',     NOW() - INTERVAL '3 days'),
  (7, 9900,  'REFUNDED','SIM-REFUND-007', NOW() - INTERVAL '3 days' + INTERVAL '5 seconds')
ON CONFLICT DO NOTHING;


-- =============================================================
-- 4.  shipment_db
--     \c shipment_db
-- =============================================================

-- Only orders 1–4 have shipment rows (saga completed successfully).
-- Orders 5, 6, 7 were cancelled — no shipment row created.
-- Order 8 is still in PAYMENT_PENDING — no shipment row yet.

INSERT INTO shipments (order_id, status, created_at, updated_at) VALUES
  (1, 'ACCEPTED',    NOW() - INTERVAL '20 days', NOW() - INTERVAL '20 days'),
  (2, 'IN_PROGRESS', NOW() - INTERVAL '18 days', NOW() - INTERVAL '16 days'),
  (3, 'SHIPPED',     NOW() - INTERVAL '15 days', NOW() - INTERVAL '12 days'),
  (4, 'DELIVERED',   NOW() - INTERVAL '10 days', NOW() - INTERVAL '7 days')
ON CONFLICT (order_id) DO UPDATE
  SET status     = EXCLUDED.status,
      updated_at = EXCLUDED.updated_at;
