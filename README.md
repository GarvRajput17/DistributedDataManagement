# Distributed Microservices Saga System

A distributed microservices project implementing an **orchestrated Saga pattern** for order processing, with reliability features for real-world failures (compensation, retries, idempotency, recovery workers, optimistic locking, and outbox processing).

## Architecture Overview

Services:

- `order-service` (`:8081`) — Saga orchestrator
- `inventory-service` (`:8082`) — stock reserve/release
- `payment-service` (`:8083`) — charge/refund
- `shipment-service` (`:8084`) — shipment create/status

Databases (PostgreSQL, database-per-service model):

- `order_db`
- `inventory_db`
- `payment_db`
- `shipment_db`

Communication model:

- **Synchronous HTTP** between services
- **Outbox table per service** for durable event intent
- **Scheduled outbox processors** with claim/lease retry model

---

## Key Distributed Systems Concepts Implemented

- Orchestrated Saga workflow
- Compensating transactions
- Idempotency keys across service calls
- Outbox pattern (all services)
- Multi-replica safe outbox claiming with lease metadata
- Retry + backoff for transient failures
- Recovery worker for stuck saga states
- Optimistic locking on `Order` (`@Version`)
- State transition guards
- BigDecimal money fields (`NUMERIC(19,2)`)

---

## Saga Flow (Order Orchestration)

1. Create order (`PENDING`)
2. Reserve inventory (`STOCK_RESERVED`)
3. Mark payment intent (`PAYMENT_PENDING`) and charge
4. On charge success: mark `PAID`
5. Create shipment
6. If any step fails, execute compensation:
   - release inventory
   - refund payment (when applicable)
   - mark order `CANCELLED`

---

## Failure Handling

### Compensation + Retry

Shipment failure and downstream transient failures create durable `compensation_tasks` with retry semantics.

### Stuck State Recovery

`OrderRecoveryService` scans stale `PENDING` / `PAYMENT_PENDING` orders and drives reconciliation.

### Multi-Replica Outbox Claiming

Outbox processors use status + lease fields (`IN_PROGRESS`, `locked_by`, `locked_until`, `attempt_count`, `next_attempt_at`) to support failover when a processing node crashes.

---

## Prerequisites

- Java 17+
- Maven
- PostgreSQL
- (Optional) k6 for load testing

---

## 1) Create Databases and Users

Run as PostgreSQL superuser:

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

CREATE DATABASE shipment_db;
CREATE USER shipment_user WITH ENCRYPTED PASSWORD 'shipment_pass';
GRANT ALL PRIVILEGES ON DATABASE shipment_db TO shipment_user;
```
