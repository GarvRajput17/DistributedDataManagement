#!/usr/bin/env bash
# Seeds customers (order_db) and inventory_stock (inventory_db) for TEST_CASES_DEMO.md.
# Idempotent: safe to re-run.
set -euo pipefail

PGPASSWORD=order_pass psql -U order_user -d order_db -v ON_ERROR_STOP=1 <<'SQL'
INSERT INTO customers (created_at, email, full_name) VALUES
  (NOW(), 'garv@example.com',   'Garv Rajput'),
  (NOW(), 'alice@example.com',  'Alice Sharma'),
  (NOW(), 'bob@example.com',    'Bob Mehta'),
  (NOW(), 'carol@example.com',  'Carol Iyer'),
  (NOW(), 'ananya@example.com', 'Ananya Rao'),
  (NOW(), 'dev@example.com',    'Dev Kapoor'),
  (NOW(), 'eva@example.com',    'Eva Nair'),
  (NOW(), 'rohan@example.com',  'Rohan Sen'),
  (NOW(), 'priya@example.com',  'Priya Bose'),
  (NOW(), 'arjun@example.com',  'Arjun Pillai')
ON CONFLICT (email) DO NOTHING;
SELECT id, email, full_name FROM customers ORDER BY id;
SQL

PGPASSWORD=inventory_pass psql -U inventory_user -d inventory_db -v ON_ERROR_STOP=1 <<'SQL'
-- product catalog (productName/unitPrice are sent by the client; only product_id+stock live here)
-- 101 Mechanical Keyboard  (cheap, in stock)
-- 102 Wireless Mouse       (cheap, in stock)
-- 103 27" Monitor          (mid)
-- 104 USB-C Hub            (plenty)
-- 105 Laptop Stand         (low stock — concurrency tests)
-- 106 Notebook             (bulk)
-- 107 Rare Item            (out of stock — failure-path)
-- 201 Premium Workstation  (priced > 200000 client-side -> triggers TC-02 payment-fail)
INSERT INTO inventory_stock (product_id, available_qty, updated_at) VALUES
  (101, 50,  NOW()),
  (102, 30,  NOW()),
  (103, 20,  NOW()),
  (104, 100, NOW()),
  (105, 15,  NOW()),
  (106, 200, NOW()),
  (107, 0,   NOW()),
  (201, 25,  NOW())
ON CONFLICT (product_id) DO UPDATE
  SET available_qty = EXCLUDED.available_qty, updated_at = NOW();
SELECT * FROM inventory_stock ORDER BY product_id;
SQL

echo "Seed complete."
