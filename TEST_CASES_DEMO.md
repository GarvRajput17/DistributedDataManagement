# Demo Test Cases (Distributed Saga + Multi-Replica Safety)

This file contains executable test cases for the scenarios you should show in demo/viva.

## Preconditions

- Apply migrations in this order:
  - `services/infra/migrations/2026-04-16_idempotency_changes.sql`
  - `services/infra/migrations/2026-04-17_phase3_phase4_changes.sql`
  - `services/infra/migrations/2026-04-18_outbox_all_services.sql`
  - `services/infra/migrations/2026-04-19_outbox_claim_leases.sql`
  - `services/infra/migrations/2026-04-20_outbox_status_constraints.sql`
- Services running (for distributed tests):
  - `order-service`: 3 replicas
  - `inventory-service`: 2 replicas
  - `payment-service`: 2 replicas
  - `shipment-service`: 2 replicas
- Seed data present for customers and inventory.

---

## TC-01: Happy Path Order Completion

- **Goal:** show normal successful saga.
- **Steps:**
  1. Call `POST /orders` with valid customer + in-stock items + payable amount.
  2. Fetch order by ID.
  3. Query `order_db.orders`, `shipment_db.shipments`, `payment_db.payment_transactions`.
- **Expected:**
  - order `status=PAID`, `process_status=PAID`
  - shipment row exists
  - payment charge row exists
  - outbox events reach `PUBLISHED`

---

## TC-02: Payment Failure Compensation

- **Goal:** show compensation when charge fails.
- **Steps:**
  1. Place order with amount that triggers payment failure rule.
  2. Query `order_db.orders` and inventory stock rows for ordered products.
- **Expected:**
  - order becomes `CANCELLED`
  - reserved stock is released
  - `ORDER_CANCELLED` outbox event exists and is published

---

## TC-03: Shipment Failure -> Persisted Compensation Tasks

- **Goal:** show persisted compensations and cancellation.
- **Steps:**
  1. Force shipment creation failure (e.g. stop/deny shipment endpoint temporarily).
  2. Place order where reserve + charge succeed.
  3. Query `order_db.compensation_tasks`.
- **Expected:**
  - compensation tasks created for refund and release
  - order marked cancelled
  - tasks either complete immediately or remain pending for retry worker

---

## TC-04: Compensation Retry After Downstream Recovery

- **Goal:** show retry loop handles transient failures.
- **Steps:**
  1. Keep payment or inventory service unavailable during compensation.
  2. Observe pending tasks with increasing attempts.
  3. Bring service back.
  4. Recheck compensation tasks.
- **Expected:**
  - attempts increment while unavailable
  - tasks complete after recovery
  - order remains terminally consistent

---

## TC-05: Recovery Worker for Stuck PAYMENT_PENDING

- **Goal:** show auto-reconciliation of stale in-flight orders.
- **Steps:**
  1. Create/leave order in `PAYMENT_PENDING` long enough to exceed timeout.
  2. Wait for scheduled recovery cycle.
  3. Query order and outbox tables.
- **Expected:**
  - order transitions to `CANCELLED`
  - compensation path triggered
  - cancellation outbox event emitted

---

## TC-06: Idempotency - Duplicate Charge/Refund/Reserve/Release

- **Goal:** prove duplicate request safety.
- **Steps:**
  1. Replay same operation with same `Idempotency-Key`.
  2. Check payment rows, inventory quantities, shipment count.
- **Expected:**
  - no double charge/refund
  - no stock double decrement/increment
  - no duplicate shipment for same order

---

## TC-07: Outbox Multi-Replica Claim Safety

- **Goal:** prove only one replica claims event at a time.
- **Steps:**
  1. Ensure multiple replicas are running.
  2. Generate burst of events.
  3. Query outbox rows during processing (`status`, `locked_by`, `locked_until`).
- **Expected:**
  - events transition `PENDING -> IN_PROGRESS -> PUBLISHED`
  - each `IN_PROGRESS` row has single `locked_by`
  - no concurrent ownership for same event row

---

## TC-08: Replica Crash After Claim (Lease Reclaim)

- **Goal:** handle server death mid-processing.
- **Steps:**
  1. Let one replica claim events (`IN_PROGRESS`).
  2. Kill that replica before publish complete.
  3. Wait for lease timeout.
  4. Observe another replica reclaim and finish.
- **Expected:**
  - stuck events are reclaimed after `locked_until`
  - events eventually publish
  - no permanent stuck `IN_PROGRESS`

---

## TC-09: Concurrent Order Update Race (Optimistic Lock)

- **Goal:** prove no silent lost updates.
- **Steps:**
  1. Trigger two competing transitions for same order (normal flow + recovery path).
  2. Observe DB/application behavior.
- **Expected:**
  - one path wins
  - stale write does not silently overwrite newer state

---

## TC-10: Load Test Under Replica Failure

- **Goal:** show throughput continuity under node failure.
- **Steps:**
  1. Start k6 load (`smoke` then `stress/arrival-rate`).
  2. Kill one order-service replica during run.
  3. Continue load and inspect error/latency trends.
- **Expected:**
  - service stays available
  - no catastrophic failure spike
  - outbox + compensation + idempotency still converge data

---

## SQL Checks to Show in Demo

- **Outbox lifecycle per service**
  - `SELECT status, count(*) FROM outbox_events GROUP BY status;`
  - `SELECT id, status, locked_by, locked_until, attempt_count, last_error FROM outbox_events ORDER BY id DESC LIMIT 20;`
- **Order consistency**
  - `SELECT id, status, process_status, track_order_status FROM orders ORDER BY id DESC LIMIT 20;`
- **Compensation state**
  - `SELECT order_id, task_type, status, attempt_count, last_error FROM compensation_tasks ORDER BY id DESC LIMIT 20;`
- **Idempotency safety**
  - payment unique key evidence:
    - `SELECT idempotency_key, count(*) FROM payment_transactions GROUP BY idempotency_key HAVING count(*) > 1;` should be empty

---

## Evidence Template (fill for each case)

- **Test ID:**
- **Date/Time:**
- **Environment (replicas):**
- **Preconditions:**
- **Steps run:**
- **Expected:**
- **Actual:**
- **DB evidence query + output snippet:**
- **Logs evidence snippet:**
- **Status:** PASS / FAIL
- **Notes:**

