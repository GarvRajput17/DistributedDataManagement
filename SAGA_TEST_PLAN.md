# Saga vs 2PC Test Plan

## Goal

Validate that the current Saga-based microservice design handles distributed failure scenarios better than a 2-phase commit (2PC) model in this architecture.

## Scope

Services under test:

- `order-service`
- `inventory-service`
- `payment-service`
- `shipment-service`

Focus areas:

- failure handling and compensation
- recovery from partial progress
- idempotency and duplicate safety
- data consistency across service boundaries

---

## Section A: Tests Where 2PC Commonly Fails (or is weak)

These are the first tests to run and document.

## A1. Coordinator crash during commit window

**Why 2PC is weak:** participants can block waiting for global decision.  
**Test setup:** emulate central coordinator failure after prepare-equivalent step.  
**Expected 2PC behavior:** in-doubt transaction; blocked or manual intervention needed.  
**Expected Saga behavior:** local commits + compensation/recovery eventually resolve.

## A2. One participant permanently unavailable

**Why 2PC is weak:** all-or-nothing transaction stalls availability.  
**Test setup:** keep `shipment-service` down during order flow.  
**Expected 2PC behavior:** global transaction cannot complete.  
**Expected Saga behavior:** order cancels; compensation executes (refund/release), order converges to consistent cancelled state.

## A3. Long-running distributed transaction contention

**Why 2PC is weak:** locks and cross-service coordination reduce throughput.  
**Test setup:** inject slow downstream response (10-30s) in payment/shipment path under load.  
**Expected 2PC behavior:** high lock wait and degraded concurrency.  
**Expected Saga behavior:** no global lock; eventual consistency with retries/recovery.

## A4. Network partition between participants

**Why 2PC is weak:** commit decision propagation uncertainty; in-doubt states.  
**Test setup:** isolate one service network path during critical step.  
**Expected 2PC behavior:** uncertain transaction outcome for some participants.  
**Expected Saga behavior:** task remains pending and is reconciled by retry/recovery worker.

## A5. Heterogeneous data store/protocol mismatch

**Why 2PC is weak:** requires XA-compatible participants and tight protocol coupling.  
**Test setup:** verify architecture assumptions with plain HTTP microservices and independent DBs.  
**Expected outcome:** 2PC not naturally supported without heavy infrastructure coupling; Saga remains viable.

---

## Section B: Core Saga Reliability Tests

## B1. Shipment failure compensation

- Trigger shipment creation failure after successful charge.
- Verify:
  - compensation tasks are persisted
  - refund + stock release executed (immediate or retried)
  - order status transitions to cancelled

## B2. Compensation retry after transient failure

- Force `payment-service` or `inventory-service` to fail compensation calls temporarily.
- Verify:
  - compensation task remains `PENDING`
  - attempt count increments
  - eventual completion after service recovery

## B3. Recovery worker for stuck `PAYMENT_PENDING`

- Create order flow that stops after marking `PAYMENT_PENDING`.
- Wait past recovery timeout.
- Verify recovery worker:
  - detects stale order
  - enqueues/reuses compensations
  - drives order to cancelled terminal state

## B4. Recovery worker for stuck `PENDING`

- Persist order in `PENDING` and simulate crash/no progression.
- Wait past pending timeout.
- Verify cancellation + outbox event emission.

## B5. Idempotent reserve/release/charge/refund/shipment-create

- Replay the same request with same `Idempotency-Key`.
- Verify no double side effect:
  - no double charge
  - no over-release/over-reserve
  - no duplicate shipment row

## B6. Outbox durability and publish loop

- Create order actions that enqueue outbox events.
- Verify:
  - rows inserted as `PENDING`
  - publisher marks them `PUBLISHED`
  - no lost event on restart (pending events picked up after restart)

## B7. Optimistic locking conflict safety

- Execute concurrent updates on same order aggregate.
- Verify one update fails/retries instead of silent overwrite.

## B8. State transition guards

- Attempt invalid transitions directly (for example `PENDING -> PAID`).
- Verify domain throws transition error and state remains unchanged.

## B9. Monetary precision safety

- Use decimal price values in request payloads.
- Verify totals are correct with `BigDecimal` math and DB storage (`NUMERIC(19,2)`).

---

## Section C: Data Consistency Assertions (for every scenario)

After each test, assert:

- `orders.status`, `orders.process_status`, `orders.track_order_status` are aligned
- `compensation_tasks` terminal or retrying as expected
- `outbox_events` moved from `PENDING` to `PUBLISHED`
- inventory stock reflects final business outcome
- payment rows reflect exactly one effective charge/refund per idempotency key
- shipment existence matches final order state

---

## Section D: Execution Matrix

- **Priority P0:** A1, A2, B1, B2, B3, B5
- **Priority P1:** A3, A4, B4, B6
- **Priority P2:** A5, B7, B8, B9

Recommended order:

1. Run Section A (2PC weakness demonstrations) for architecture justification.
2. Run P0 Saga tests for reliability confidence.
3. Run P1/P2 for production readiness.

---

## Section E: Evidence to Capture

For each case collect:

- API request/response logs
- DB snapshots before/after (relevant rows only)
- service logs with timestamps and correlation identifiers
- pass/fail decision with reason

Use this format per test:

- `Test ID`
- `Preconditions`
- `Steps`
- `Expected Result`
- `Actual Result`
- `Status (PASS/FAIL)`
- `Notes / defects`

