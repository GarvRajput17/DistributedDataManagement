# Distributed Services Setup

This folder contains the split services from the monolith:

- `order-service` (port `8081`, DB `order_db`)
- `inventory-service` (port `8082`, DB `inventory_db`)
- `payment-service` (port `8083`, DB `payment_db`)

Communication between services is **synchronous HTTP** (order service calls inventory and payment). There is **no message broker** in this setup; saga orchestration can be built on top of these calls.

## 1) Create databases and users

Run in `psql` as a superuser:

```sql
CREATE DATABASE order_db;
CREATE USER order_user WITH ENCRYPTED PASSWORD 'order_pass';
GRANT ALL PRIVILEGES ON DATABASE order_db TO order_user;

CREATE DATABASE inventory_db;
CREATE USER inventory_user WITH ENCRYPTED PASSWORD 'inventory_pass';
GRANT ALL PRIVILEGES ON DATABASE inventory_db TO inventory_user;

CREATE DATABASE payment_db;
CREATE USER payment_user WITH ENCRYPTED PASSWORD 'payment_pass';
GRANT ALL PRIVILEGES ON DATABASE payment_db TO payment_user;
```

## 2) Seed Inventory DB with stock

Connect to `inventory_db` and insert a few products:

```sql
INSERT INTO inventory_stock (product_id, available_qty, updated_at) VALUES
(1, 10, now()),
(2, 10, now()),
(3, 10, now());
```

## 2.5) Run schema migration for idempotency changes

Run the SQL in:

- `services/infra/migrations/2026-04-16_idempotency_changes.sql`

This migration:

- creates `inventory_idempotency_records` in `inventory_db`
- adds `operation_type` and `idempotency_key` to `payment_transactions` in `payment_db`
- backfills legacy rows and enforces uniqueness for `idempotency_key`

## 2.6) Run schema migration for Phase 3/4 updates

Run the SQL in:

- `services/infra/migrations/2026-04-17_phase3_phase4_changes.sql`

This migration:

- converts money fields to `NUMERIC(19,2)` (`orders.order_total`, `order_items.unit_price_`, `payment_transactions.amount_`)
- adds `orders.version` for optimistic locking
- creates `outbox_events` in `order_db` for durable event publishing

## 2.7) Run schema migration for outbox in all services

Run the SQL in:

- `services/infra/migrations/2026-04-18_outbox_all_services.sql`

This migration creates `outbox_events` tables and status indexes in:

- `inventory_db`
- `payment_db`
- `shipment_db`

## 2.8) Run schema migration for outbox claim leases

Run the SQL in:

- `services/infra/migrations/2026-04-19_outbox_claim_leases.sql`

This migration adds multi-replica safe claim/lease columns to outbox tables in all service databases:

- `attempt_count`, `next_attempt_at`
- `locked_by`, `locked_until`
- `last_error`, `updated_at`

## 2.9) Run schema hardening for outbox status constraints

Run the SQL in:

- `services/infra/migrations/2026-04-20_outbox_status_constraints.sql`

This migration:

- enforces allowed outbox status values (`PENDING`, `IN_PROGRESS`, `FAILED`, `PUBLISHED`)
- sets default status to `PENDING`
- backfills null-safe defaults for `next_attempt_at` and `updated_at`

## 3) Seed Order DB with customers

Connect to `order_db` and insert:

```sql
INSERT INTO customers (full_name, email, created_at) VALUES
('Aarav Sharma', 'aarav@shop.com', now()),
('Diya Patel', 'diya@shop.com', now());
```

## 4) Start services

Run each in a separate terminal:

```bash
cd "services/inventory-service" && mvn spring-boot:run
cd "services/payment-service" && mvn spring-boot:run
cd "services/order-service" && mvn spring-boot:run
```

## 5) Place an order (through order service)

```bash
curl -X POST http://localhost:8081/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerEmail":"aarav@shop.com",
    "items":[
      {"productId":1,"productName":"Wireless Mouse","quantity":1,"unitPrice":1299},
      {"productId":2,"productName":"Mechanical Keyboard","quantity":1,"unitPrice":5999}
    ]
  }'
```

## 6) Load / stress testing with k6

Scripts and instructions live in `services/k6/` (see `services/k6/README.md`). Quick start after all services are up:

```bash
cd services/k6 && k6 run place-order-smoke.js
```
