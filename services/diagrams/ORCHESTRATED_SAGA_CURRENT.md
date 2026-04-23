# Orchestrated Saga — current architecture (PlantUML)

Diagrams for the **orchestration-based Saga**: HTTP between services, **outbox** in `order_db`, **compensation_tasks** with retries, **OrderRecoveryService**, **idempotency** headers, **k6** on `POST /orders`.

## Source file (use this)

All diagrams live in **`ORCHESTRATED_SAGA_CURRENT.puml`** (three `@startuml` … `@enduml` blocks). The **component** diagram uses a light background, colored service rectangles (blue / green / yellow / pink), yellow database nodes, and orange notes — same style as your reference diagram.

1. **Components** — services, DBs, orchestrator, clients, outbox/compensation/recovery.
2. **Sequence** — happy path and failure branches (conceptual).
3. **State** — `ProcessStatus` transitions.

### How to render

- **Online:** copy the contents of `ORCHESTRATED_SAGA_CURRENT.puml` into [PlantUML Web Server](https://www.plantuml.com/plantuml/uml/) (or use a VS Code / IntelliJ PlantUML extension with the file open).
- **CLI:** with [PlantUML JAR](https://plantuml.com/download) installed:
  ```bash
  cd services/diagrams
  java -jar plantuml.jar ORCHESTRATED_SAGA_CURRENT.puml
  ```
  This emits one image per diagram in the file.

## Comparison vs earlier “HTTP only” sketch

| Concern | Earlier sketch | Current implementation |
|--------|----------------|-------------------------|
| Shipment | Sometimes omitted | Step after payment |
| Failure after pay | Inline refund/release | **compensation_tasks** + retries |
| Stuck mid-saga | Manual | **OrderRecoveryService** (`PENDING` / `PAYMENT_PENDING`) |
| Duplicate retries | Risky | **Idempotency-Key** + DB dedupe |
| Audit / notify | None | **outbox_events** + publisher |
| Concurrency | None | **`@Version`** + transition guards |
| Load testing | ad hoc | **k6** → `POST /orders` |

## Database ERD (class / entity diagram)

- **`DATABASE_ERD_CURRENT.puml`** — PostgreSQL packages per service: `customers`, `orders` (with `version`, `NUMERIC` totals), `order_items`, `outbox_events`, `compensation_tasks`, inventory idempotency, payment idempotency columns, `shipments`, plus dotted logical cross-service references.

## Related repo files

- Mermaid (legacy): `services/architecture-current-setup.mmd`, `services/architecture-saga-patterns.mmd`
- Tests: `SAGA_TEST_PLAN.md` (repo root)
- k6: `services/k6/`
