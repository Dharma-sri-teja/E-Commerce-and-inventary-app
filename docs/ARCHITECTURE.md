# Architecture & Database Design

## 1. Layered Architecture

Kestrel Commerce follows a domain-oriented layered architecture inside `com.kestrelcommerce.platform`:

- **Controller layer** — REST endpoints, Bean Validation (`@Valid`), `@PreAuthorize` defense-in-depth, explicit HTTP status codes, OpenAPI annotations. Never returns JPA entities directly.
- **Facade / Orchestration layer** (`OrderPlacementFacade`) — non-transactional boundary handling idempotency key validation, SHA-256 request fingerprinting, and duplicate-key race recovery outside the inner database transaction.
- **Service layer** — cohesive `@Transactional` business logic, pessimistic locking, audit logging, server-side pricing calculations.
- **Repository layer** — Spring Data JPA repositories with JPQL projections, `Specification` dynamic queries, and explicit `PESSIMISTIC_WRITE` lock queries.
- **Persistence & Migrations** — Flyway manages all DDL (`ddl-auto: validate` ensures entities never drift silently from SQL migrations).

## 2. Relational Schema (10 Tables)

All tables use `UUID` primary keys, `TIMESTAMP WITH TIME ZONE` UTC timestamps, and `NUMERIC(12, 2)` monetary amounts.

| Table | Purpose | Key Constraints & Indexes |
| --- | --- | --- |
| `users` | Accounts & roles (`CUSTOMER`, `ADMIN`) | `uk_users_email`, `chk_users_role`, `idx_users_role_active` |
| `categories` | Product taxonomy | `uk_categories_name`, `uk_categories_slug` |
| `products` | Sellable SKUs, pricing, lifecycle status | `uk_products_sku`, `uk_products_slug`, `fk_products_category` (`RESTRICT`), `chk_products_price_non_negative`, `chk_products_status` |
| `inventory` | One-to-one stock state per product | `uk_inventory_product`, `chk_inventory_available_non_negative`, `chk_inventory_reserved_non_negative`, optimistic `version` |
| `inventory_transactions` | Append-only audit ledger of every stock delta | `chk_inv_tx_type`, `chk_inv_tx_delta_nonzero`, `chk_inv_tx_math` (`after = before + delta`), `idx_inv_tx_product_created` |
| `carts` | One shopping cart per customer | `uk_carts_user`, `ON DELETE CASCADE` from `users` |
| `cart_items` | Line items with price snapshot | `uk_cart_items_cart_product`, `chk_cart_items_qty_positive` |
| `orders` | Order header, address snapshot, idempotency metadata | `uk_orders_order_number`, `uk_orders_user_idempotency (user_id, idempotency_key)`, `chk_orders_total_matches` |
| `order_items` | Immutable purchase snapshot | `uk_order_items_order_product`, `chk_order_items_line_total` (`line_total = unit_price * quantity`) |
| `payments` | Payment authorization/capture/refund record | `uk_payments_order`, `uk_payments_reference`, `chk_payments_method`, `chk_payments_status` |

### Vendor-Specific Tuning
- `db/migration/common/V1__init_schema.sql` & `V2__seed_catalog.sql`: ANSI/PostgreSQL-compatible schema and catalog seed (runs identically on PostgreSQL 16 and H2 PostgreSQL mode in tests).
- `db/migration/postgresql/V3__postgresql_tuning.sql`: PostgreSQL-only partial indexes (active storefront products, low-stock reorder scans, open fulfillment orders) and lower-cased functional search index on `products(LOWER(name))`.

## 3. Concurrency, Locking & Overselling Prevention

1. **Isolation Level**: Order placement and cancellation execute under `@Transactional(isolation = Isolation.READ_COMMITTED)`. In PostgreSQL, `READ_COMMITTED` combined with `SELECT ... FOR UPDATE` reads the latest committed row version after acquiring the lock, avoiding lost updates without spurious serialization aborts across unrelated SKUs.
2. **Pessimistic Row Locking**: `InventoryRepository.findByProductIdForUpdate` acquires a `PESSIMISTIC_WRITE` lock with a 5-second lock timeout strictly on the `inventory` row (no `JOIN FETCH` lock bloat on `products`).
3. **Deterministic Lock Ordering (Deadlock Avoidance)**: Before locking, requested `productId` values are collected into a `TreeMap<UUID, Integer>` (or sorted during cancellation). Concurrent orders containing `{A, B}` and `{B, A}` always lock in identical ascending UUID order, eliminating circular wait deadlocks.
4. **Defense-in-Depth Constraints**:
   - Database `CHECK (available_quantity >= 0)` guarantees stock can never go negative even under direct SQL writes.
   - JPA `@Version` provides optimistic concurrency protection as a secondary guard.
5. **Immutable Audit Invariant**: `inventory_transactions` enforces `quantity_after = quantity_before + quantity_delta` at the database level.

## 4. Idempotent Order Creation

1. Client supplies `Idempotency-Key` header (1–128 chars, `[A-Za-z0-9-_.:]`).
2. `OrderPlacementFacade` computes a SHA-256 `request_fingerprint` over the canonical request (shipping address, payment method, `cardLast4`, notes, and sorted explicit items or `source=CART` marker so post-checkout cart clearing never breaks retries).
3. Fast-path lookup checks `(user_id, idempotency_key)`:
   - Matching fingerprint -> returns `200 OK`, `Idempotency-Replayed: true`, original order.
   - Different fingerprint -> throws `409 Conflict` (`IDEMPOTENCY_CONFLICT`).
4. Inside `OrderService.executeOrderPlacement`, the `Order` row is flushed (`saveAndFlush`) **before** modifying inventory rows so concurrent duplicates fail fast on `uk_orders_user_idempotency`.
5. If two identical requests race past step 3, the losing transaction rolls back completely and `OrderPlacementFacade` catches `DataIntegrityViolationException`, reads the winning order in a fresh transaction, verifies the fingerprint, and returns it cleanly with `Idempotency-Replayed: true`.

## 5. Order Cancellation & Double-Restock Prevention

- `OrderRepository.findByIdForUpdate` acquires a `PESSIMISTIC_WRITE` lock on the `orders` row first.
- Only `PENDING_PAYMENT`, `CONFIRMED`, and `PROCESSING` orders are cancellable.
- Concurrent cancellation requests serialize on the order lock; the second sees `CANCELLED` and receives `409 Conflict` (`ORDER_NOT_CANCELLABLE`).
- Stock restoration locks all `inventory` rows in ascending `productId` order, writes `ORDER_CANCELLED` ledger entries, and moves payment status from `CAPTURED` -> `REFUNDED` (or `AUTHORIZED`/`PENDING` -> `VOIDED`).

## 6. Security Model

- Passwords hashed with `BCryptPasswordEncoder(12)`.
- Stateless HS256 JWT signed via `jjwt` 0.12.6 with configurable secret, issuer check, and expiration.
- `JwtAuthenticationFilter` reloads the user record so account deactivation or role updates take effect immediately on existing tokens.
- Registration always forces `UserRole.CUSTOMER`.
- Admin routes are protected by both `SecurityFilterChain` path rules (`/api/v1/admin/**`) and method-level `@PreAuthorize("hasRole('ADMIN')")`.
- Structured JSON error responses (`ApiErrorResponse`) are emitted for controller, validation, authentication (`401`), and authorization (`403`) failures without exposing stack traces.
