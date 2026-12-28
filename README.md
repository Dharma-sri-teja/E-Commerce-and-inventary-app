# Kestrel Commerce Platform

An original full-stack e-commerce and inventory management application built with **Java 21**, **Spring Boot 3.4**, **PostgreSQL 16**, **Flyway**, **React 18**, **TypeScript**, **Tailwind CSS**, and **Axios**.

Engineered around transactional integrity: pessimistic row-level inventory locking, deterministic UUID lock ordering (deadlock prevention), database-level non-negative stock constraints, append-only inventory transaction ledgering, and race-safe idempotent checkout.

## Key Capabilities

### Customer Storefront
- Registration and login with BCrypt password hashing (cost 12) and stateless JWT authentication.
- Public catalog browsing with full-text search, category filtering, price bounds, in-stock filter, sorting, and pagination.
- Product detail pages showing live warehouse stock status and SKU metadata.
- Persistent shopping cart with live price-change and stock-insufficiency warnings, plus free-shipping progress tracking.
- Idempotent checkout with client-generated `Idempotency-Key` protection (simulated payment adapter for safe local testing).
- Order history with shipment/payment status tracking and self-service cancellation (atomic stock restoration and refund/void).

### Admin Operations Console
- Analytics dashboard: gross revenue, active/cancelled order counts, AOV, low/out-of-stock alerts, 7/14/30-day revenue trend SVG chart, fulfillment pipeline breakdown, top products, and recent orders.
- Product and category management: create SKUs with opening stock (auto-logs `INITIAL_STOCK`), edit pricing/status, archive listings without breaking historical orders.
- Inventory management: low-stock and out-of-stock filters, row-locked manual adjustments (`RESTOCK`, `ADJUSTMENT_IN`, `ADJUSTMENT_OUT`, `DAMAGE`), reorder threshold & warehouse bin configuration, and immutable transaction ledger viewer.
- Order management: status progression (`PENDING_PAYMENT -> CONFIRMED -> PROCESSING -> SHIPPED -> DELIVERED`) and cancellable rollback with automatic restocking.
- Customer & user directory: search/filter users, view order counts and lifetime spend, toggle account active status (immediately revokes JWT access), and manage roles with self-lockout safeguards.

## Architecture Overview

```
kestrel-platform/
├── backend/                     # Spring Boot 3.4 REST API (Maven, Java 21)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/kestrelcommerce/platform/
│       │   ├── analytics/       # Admin KPI & trend aggregation
│       │   ├── auth/            # Register, login, profile endpoints & DTOs
│       │   ├── cart/            # Persistent shopping cart & live totals
│       │   ├── catalog/         # Categories, products, Specifications, SlugUtils
│       │   ├── common/          # Exceptions, GlobalExceptionHandler, CorrelationIdFilter
│       │   ├── config/          # AppProperties, SecurityConfig, OpenAPI, dev seeder
│       │   ├── inventory/       # Locked stock operations & immutable ledger
│       │   ├── order/           # OrderPlacementFacade (idempotency), OrderService, Payment
│       │   ├── security/        # JwtTokenProvider, JwtAuthenticationFilter, handlers
│       │   └── user/            # User entity, repo, admin user management
│       ├── main/resources/
│       │   ├── application*.yml
│       │   ├── logback-spring.xml
│       │   └── db/migration/
│       │       ├── common/      # V1__init_schema.sql, V2__seed_catalog.sql
│       │       └── postgresql/  # V3__postgresql_tuning.sql (partial & functional indexes)
│       └── test/                # JUnit 5, Mockito, MockMvc & multi-threaded concurrency tests
├── frontend/                    # React 18 + TypeScript + Tailwind CSS + Axios (Vite)
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/
│       ├── api/                 # Axios client, interceptors, typed endpoint modules
│       ├── components/          # BrandMark, ProductArtwork (original SVG), Modal, Pagination
│       ├── context/             # AuthContext, CartContext, ToastContext
│       ├── layouts/             # StorefrontLayout, AdminLayout
│       └── pages/               # Customer pages & /admin/* operational console
├── docs/
│   ├── ARCHITECTURE.md          # Locking, isolation, idempotency, and schema design
│   └── API.md                   # Complete REST endpoint reference
├── docker-compose.yml           # PostgreSQL 16 + backend + nginx-served frontend
└── .env.example                 # Environment variable template
```

## Quick Start (Docker Compose)

1. Copy `.env.example` to `.env` and replace placeholder secrets (`POSTGRES_PASSWORD`, `JWT_SECRET`, demo passwords).
2. Launch all services:
   ```bash
   docker compose up --build
   ```
3. Access the platform:
   - Storefront: `http://localhost:3000`
   - Backend API: `http://localhost:8080/api/v1`
   - OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui.html`
   - Health check: `http://localhost:8080/actuator/health`

## Local Development Without Docker

### Backend
Requires **Java 21** (Spring Boot 3.4 also compiles under JDK 17 with `-Djava.version=17` override), **Maven 3.9+**, and **PostgreSQL 16**.

```bash
cd backend
# Run tests (uses isolated H2 PostgreSQL compatibility mode)
mvn test

# Run against PostgreSQL (dev profile seeds catalog + optional demo accounts)
export DB_URL=jdbc:postgresql://localhost:5432/kestrel_commerce
export DB_USERNAME=kestrel
export DB_PASSWORD=your_password
mvn spring-boot:run
```

> **Dev-only demo accounts** (created only when `SPRING_PROFILES_ACTIVE=dev` and `app.seed.demo-users=true`; disabled in `prod`):
> - Admin: `admin@kestrel.local` / `Admin@12345` (override via `DEMO_ADMIN_EMAIL` / `DEMO_ADMIN_PASSWORD`)
> - Customer: `maya@kestrel.local` / `Customer@12345` (override via `DEMO_CUSTOMER_EMAIL` / `DEMO_CUSTOMER_PASSWORD`)

### Frontend
Requires **Node.js 20+** and **npm 10+**.

```bash
cd frontend
npm install
npm run dev
```

Vite serves the app on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

## Running the Test Suite

```bash
cd backend
mvn test
```

Tests verify:
- Registration validation, password hashing, email normalization, duplicate rejection (`AuthServiceTest`).
- JWT enforcement, role-based access control, deactivated token revocation (`AuthAndAuthorizationIntegrationTest`).
- Product creation with opening stock and duplicate SKU conflict handling (`ProductServiceTest`).
- Manual inventory adjustments, insufficient stock guards, and rejected system ledger types (`InventoryServiceTest`).
- End-to-end cart checkout, idempotent replay, payload conflict detection, insufficient stock rollback, ownership checks, shipped-order cancellation rejection, double-cancel rejection, and catalog filtering (`OrderFlowIntegrationTest`).
- Admin analytics KPI deltas, active vs. cancelled revenue exclusion, trend series length, and low-stock alert reporting (`AdminAnalyticsIntegrationTest`).
- Multi-threaded concurrency (`OrderConcurrencyIntegrationTest`):
  - 20 simultaneous buyers competing for 5 units -> exactly 5 succeed, 0 oversold, 5 `SALE` ledger entries.
  - 8 simultaneous duplicate `Idempotency-Key` submissions -> 1 created, 7 replayed, single stock deduction.
  - 12 simultaneous multi-item orders with reversed product ordering -> zero deadlocks.
  - 6 simultaneous cancellations of one order -> 1 succeeds, 5 rejected, stock restored once.

## Security & Operational Notes

- Production profile (`SPRING_PROFILES_ACTIVE=prod`) **fails fast at startup** if `JWT_SECRET` is still set to the development default.
- Structured JSON logs (Logstash format via Spring Boot 3.4) are enabled automatically in `prod`. Every HTTP request carries a sanitized `X-Request-Id` correlation header propagated via Logback MDC alongside `userId`.
- All payment handling is implemented through `PaymentProcessor` using `SimulatedPaymentProcessor` for safe local development—never enter real card numbers.
- See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for deep technical details on database locking, isolation, schema constraints, and Flyway migrations, and [docs/API.md](docs/API.md) for endpoint contracts.
