# Kestrel Commerce REST API Reference

Base URL: `/api/v1`  
Interactive Swagger UI: `/swagger-ui.html`  
OpenAPI JSON: `/v3/api-docs`

All error responses follow a uniform JSON structure:
```json
{
  "timestamp": "2026-12-23T12:00:00Z",
  "status": 409,
  "errorCode": "INSUFFICIENT_STOCK",
  "message": "Insufficient stock for 'Walnut Riser Desk Shelf': requested 30, available 24",
  "path": "/api/v1/orders",
  "requestId": "c0b912b4-0058-4ad9-b66c-213fc85840c9"
}
```

## Authentication (`/auth`)
| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| `POST` | `/auth/register` | Public | Register a new `CUSTOMER` account; returns `201` + JWT |
| `POST` | `/auth/login` | Public | Authenticate email/password; returns `200` + JWT |
| `GET` | `/auth/me` | Bearer JWT | Return current user profile |

## Public Catalog (`/categories`, `/products`)
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/categories` | List active categories with active product counts |
| `GET` | `/categories/{id}` | Get single category |
| `GET` | `/products` | Paginated search & filter (`q`, `categoryId`, `category`, `minPrice`, `maxPrice`, `inStockOnly`, `sort`, `page`, `size`) |
| `GET` | `/products/{id}` | Get active product detail by UUID |
| `GET` | `/products/slug/{slug}` | Get active product detail by slug |

## Shopping Cart (`/cart`) — Authenticated
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/cart` | Get cart with live stock, price drift flags, and tax/shipping estimates |
| `POST` | `/cart/items` | Add or increment product quantity (`{ productId, quantity }`) |
| `PUT` | `/cart/items/{productId}` | Set exact line-item quantity (`{ quantity }`) |
| `DELETE` | `/cart/items/{productId}` | Remove single product from cart |
| `DELETE` | `/cart` | Clear entire cart |

## Orders (`/orders`) — Authenticated
| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/orders` | Place order idempotently (requires `Idempotency-Key` header). Returns `201` (`Idempotency-Replayed: false`) or `200` (`Idempotency-Replayed: true`). Omit `items` to check out the shopping cart. |
| `GET` | `/orders` | Paginated order history for authenticated customer |
| `GET` | `/orders/{orderId}` | Order detail (owner or `ADMIN`) |
| `POST` | `/orders/{orderId}/cancel` | Cancel cancellable order and atomically restore stock & refund/void payment |

## Administration (`/admin/**`) — `ADMIN` Role Required
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/admin/analytics/dashboard?days=14` | KPIs, revenue trend, status counts, top products, low-stock alerts, recent orders |
| `GET` | `/admin/categories` | List all categories including inactive |
| `POST` | `/admin/categories` | Create category |
| `PUT` | `/admin/categories/{id}` | Update category |
| `DELETE` | `/admin/categories/{id}` | Delete unused category |
| `GET` | `/admin/products` | List/filter products across all statuses |
| `GET` | `/admin/products/{id}` | Get any product by ID |
| `POST` | `/admin/products` | Create product + initial inventory + `INITIAL_STOCK` ledger entry |
| `PUT` | `/admin/products/{id}` | Update product metadata/price/category/status |
| `DELETE` | `/admin/products/{id}` | Archive product (`status=ARCHIVED`) |
| `GET` | `/admin/inventory` | Paginated inventory (`q`, `lowStockOnly`, `outOfStockOnly`) |
| `GET` | `/admin/inventory/{productId}` | Single product inventory record |
| `POST` | `/admin/inventory/{productId}/adjust` | Row-locked adjustment (`RESTOCK`, `ADJUSTMENT_IN`, `ADJUSTMENT_OUT`, `DAMAGE`) |
| `PATCH` | `/admin/inventory/{productId}/settings` | Update reorder threshold and warehouse bin location |
| `GET` | `/admin/inventory/transactions` | Full ledger (`productId`, `type`, `page`, `size`) |
| `GET` | `/admin/inventory/{productId}/transactions` | Per-product ledger |
| `GET` | `/admin/orders` | List/filter all orders (`status`, `q`, `page`, `size`) |
| `PATCH` | `/admin/orders/{orderId}/status` | Transition fulfillment status (`CANCELLED` delegates to atomic cancel/restock) |
| `GET` | `/admin/users` | Paginated users with order count and total spend |
| `PATCH` | `/admin/users/{userId}/status` | Enable/disable user account (self-deactivation blocked) |
| `PATCH` | `/admin/users/{userId}/role` | Update role (self-demotion blocked) |
