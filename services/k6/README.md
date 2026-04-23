# k6 load and stress tests

[k6](https://k6.io/) is a CLI load-testing tool. These scripts hit `order-service` (which fans out to inventory, payment, and shipment).

## Install k6

- **macOS (Homebrew):** `brew install k6`
- **Other:** see [k6 installation](https://grafana.com/docs/k6/latest/set-up/install-k6/)

## Prerequisites

1. Databases migrated and seeded (see `services/README.md`).
2. All four services running:
   - `inventory-service` (8082)
   - `payment-service` (8083)
   - `shipment-service` (8084)
   - `order-service` (8081)

## Environment variables

| Variable | Default | Description |
|----------|---------|-------------|
| `BASE_URL` | `http://localhost:8081` | `order-service` root URL |
| `CUSTOMER_EMAIL` | `aarav@shop.com` | Must exist in `customers` |
| `PRODUCT_ID_A` | `1` | First line item `productId` (must exist in `inventory_stock`) |
| `PRODUCT_ID_B` | `2` | Second line item `productId` |

## Run smoke (sanity)

Few virtual users, short duration — verifies the stack responds without errors.

```bash
cd services/k6
k6 run place-order-smoke.js
```

## Run load / stress

**Ramping VUs** — gradually increases concurrent users (good for finding breaking points):

```bash
k6 run place-order-stress.js
```

**Constant arrival rate** — fixed requests per second regardless of latency (good for SLA / capacity):

```bash
k6 run place-order-arrival-rate.js
```

Override base URL:

```bash
BASE_URL=http://host.docker.internal:8081 k6 run place-order-smoke.js
```

## Interpreting results

- Watch `http_req_failed`, `http_req_duration`, and custom `checks`.
- For Saga debugging under load: correlate timestamps with DB rows (`orders`, `compensation_tasks`, `outbox_events`) and service logs.
- Stress tests will eventually exhaust inventory or hit payment simulation limits; refresh seed data between long runs if needed.

## CI (optional)

Run smoke in CI with a short duration:

```bash
k6 run --duration 30s --vus 2 place-order-smoke.js
```

Full stress suites are usually run manually or on a scheduled job against a non-prod environment.
