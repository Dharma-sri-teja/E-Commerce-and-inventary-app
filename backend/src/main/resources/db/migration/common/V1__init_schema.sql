-- Kestrel Commerce Platform - Core Relational Schema (V1)
-- Compatible with PostgreSQL 16+ and H2 PostgreSQL compatibility mode.

CREATE TABLE users (
    id              UUID            PRIMARY KEY,
    email           VARCHAR(255)    NOT NULL,
    password_hash   VARCHAR(255)    NOT NULL,
    full_name       VARCHAR(120)    NOT NULL,
    role            VARCHAR(20)     NOT NULL,
    active          BOOLEAN         NOT NULL DEFAULT TRUE,
    version         BIGINT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('CUSTOMER', 'ADMIN'))
);

CREATE INDEX idx_users_role_active ON users (role, active);
CREATE INDEX idx_users_created_at ON users (created_at DESC);

CREATE TABLE categories (
    id              UUID            PRIMARY KEY,
    name            VARCHAR(100)    NOT NULL,
    slug            VARCHAR(120)    NOT NULL,
    description     TEXT,
    active          BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_categories_name UNIQUE (name),
    CONSTRAINT uk_categories_slug UNIQUE (slug)
);

CREATE TABLE products (
    id              UUID            PRIMARY KEY,
    sku             VARCHAR(64)     NOT NULL,
    name            VARCHAR(180)    NOT NULL,
    slug            VARCHAR(200)    NOT NULL,
    description     TEXT            NOT NULL,
    price           NUMERIC(12, 2)  NOT NULL,
    currency        VARCHAR(3)      NOT NULL DEFAULT 'USD',
    category_id     UUID            NOT NULL,
    image_url       VARCHAR(512),
    status          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT uk_products_slug UNIQUE (slug),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT chk_products_price_non_negative CHECK (price >= 0),
    CONSTRAINT chk_products_status CHECK (status IN ('ACTIVE', 'DRAFT', 'ARCHIVED'))
);

CREATE INDEX idx_products_category_status ON products (category_id, status);
CREATE INDEX idx_products_status_price ON products (status, price);
CREATE INDEX idx_products_created_at ON products (created_at DESC);

CREATE TABLE inventory (
    id                  UUID            PRIMARY KEY,
    product_id          UUID            NOT NULL,
    available_quantity  INTEGER         NOT NULL,
    reserved_quantity   INTEGER         NOT NULL DEFAULT 0,
    reorder_threshold   INTEGER         NOT NULL DEFAULT 10,
    warehouse_location  VARCHAR(64),
    version             BIGINT          NOT NULL DEFAULT 0,
    updated_at          TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_inventory_product UNIQUE (product_id),
    CONSTRAINT fk_inventory_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT chk_inventory_available_non_negative CHECK (available_quantity >= 0),
    CONSTRAINT chk_inventory_reserved_non_negative CHECK (reserved_quantity >= 0),
    CONSTRAINT chk_inventory_reorder_non_negative CHECK (reorder_threshold >= 0)
);

CREATE INDEX idx_inventory_low_stock ON inventory (available_quantity, reorder_threshold);

CREATE TABLE inventory_transactions (
    id                  UUID            PRIMARY KEY,
    inventory_id        UUID            NOT NULL,
    product_id          UUID            NOT NULL,
    transaction_type    VARCHAR(30)     NOT NULL,
    quantity_delta      INTEGER         NOT NULL,
    quantity_before     INTEGER         NOT NULL,
    quantity_after      INTEGER         NOT NULL,
    reference_type      VARCHAR(30)     NOT NULL,
    reference_id        UUID,
    reason              VARCHAR(255)    NOT NULL,
    performed_by        UUID,
    created_at          TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT fk_inv_tx_inventory FOREIGN KEY (inventory_id) REFERENCES inventory (id) ON DELETE RESTRICT,
    CONSTRAINT fk_inv_tx_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT,
    CONSTRAINT fk_inv_tx_user FOREIGN KEY (performed_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_inv_tx_type CHECK (transaction_type IN (
        'INITIAL_STOCK',
        'RESTOCK',
        'SALE',
        'ORDER_CANCELLED',
        'ADJUSTMENT_IN',
        'ADJUSTMENT_OUT',
        'DAMAGE'
    )),
    CONSTRAINT chk_inv_tx_reference_type CHECK (reference_type IN ('ORDER', 'MANUAL', 'SYSTEM')),
    CONSTRAINT chk_inv_tx_delta_nonzero CHECK (quantity_delta <> 0),
    CONSTRAINT chk_inv_tx_before_non_negative CHECK (quantity_before >= 0),
    CONSTRAINT chk_inv_tx_after_non_negative CHECK (quantity_after >= 0),
    CONSTRAINT chk_inv_tx_math CHECK (quantity_after = quantity_before + quantity_delta)
);

CREATE INDEX idx_inv_tx_product_created ON inventory_transactions (product_id, created_at DESC);
CREATE INDEX idx_inv_tx_inventory_created ON inventory_transactions (inventory_id, created_at DESC);
CREATE INDEX idx_inv_tx_reference ON inventory_transactions (reference_type, reference_id);
CREATE INDEX idx_inv_tx_type ON inventory_transactions (transaction_type);

CREATE TABLE carts (
    id              UUID            PRIMARY KEY,
    user_id         UUID            NOT NULL,
    version         BIGINT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_carts_user UNIQUE (user_id),
    CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE cart_items (
    id                      UUID            PRIMARY KEY,
    cart_id                 UUID            NOT NULL,
    product_id              UUID            NOT NULL,
    quantity                INTEGER         NOT NULL,
    unit_price_snapshot     NUMERIC(12, 2)  NOT NULL,
    created_at              TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at              TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_cart_items_cart_product UNIQUE (cart_id, product_id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT chk_cart_items_qty_positive CHECK (quantity > 0),
    CONSTRAINT chk_cart_items_price_non_negative CHECK (unit_price_snapshot >= 0)
);

CREATE INDEX idx_cart_items_cart ON cart_items (cart_id);

CREATE TABLE orders (
    id                      UUID            PRIMARY KEY,
    order_number            VARCHAR(32)     NOT NULL,
    user_id                 UUID            NOT NULL,
    status                  VARCHAR(24)     NOT NULL,
    idempotency_key         VARCHAR(128)    NOT NULL,
    request_fingerprint     VARCHAR(64)     NOT NULL,
    subtotal_amount         NUMERIC(12, 2)  NOT NULL,
    tax_amount              NUMERIC(12, 2)  NOT NULL,
    shipping_amount         NUMERIC(12, 2)  NOT NULL,
    total_amount            NUMERIC(12, 2)  NOT NULL,
    currency                VARCHAR(3)      NOT NULL DEFAULT 'USD',
    shipping_recipient      VARCHAR(120)    NOT NULL,
    shipping_line1          VARCHAR(200)    NOT NULL,
    shipping_line2          VARCHAR(200),
    shipping_city           VARCHAR(100)    NOT NULL,
    shipping_state          VARCHAR(100),
    shipping_postal_code    VARCHAR(24)     NOT NULL,
    shipping_country        VARCHAR(2)      NOT NULL,
    notes                   VARCHAR(500),
    cancelled_reason        VARCHAR(255),
    cancelled_at            TIMESTAMP WITH TIME ZONE,
    cancelled_by            UUID,
    version                 BIGINT          NOT NULL DEFAULT 0,
    created_at              TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at              TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_orders_order_number UNIQUE (order_number),
    CONSTRAINT uk_orders_user_idempotency UNIQUE (user_id, idempotency_key),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_orders_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_orders_status CHECK (status IN (
        'PENDING_PAYMENT',
        'CONFIRMED',
        'PROCESSING',
        'SHIPPED',
        'DELIVERED',
        'CANCELLED'
    )),
    CONSTRAINT chk_orders_subtotal_non_negative CHECK (subtotal_amount >= 0),
    CONSTRAINT chk_orders_tax_non_negative CHECK (tax_amount >= 0),
    CONSTRAINT chk_orders_shipping_non_negative CHECK (shipping_amount >= 0),
    CONSTRAINT chk_orders_total_matches CHECK (total_amount = subtotal_amount + tax_amount + shipping_amount)
);

CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_status_created ON orders (status, created_at DESC);
CREATE INDEX idx_orders_created_at ON orders (created_at DESC);

CREATE TABLE order_items (
    id              UUID            PRIMARY KEY,
    order_id        UUID            NOT NULL,
    product_id      UUID            NOT NULL,
    product_sku     VARCHAR(64)     NOT NULL,
    product_name    VARCHAR(180)    NOT NULL,
    unit_price      NUMERIC(12, 2)  NOT NULL,
    quantity        INTEGER         NOT NULL,
    line_total      NUMERIC(12, 2)  NOT NULL,
    CONSTRAINT uk_order_items_order_product UNIQUE (order_id, product_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT,
    CONSTRAINT chk_order_items_price_non_negative CHECK (unit_price >= 0),
    CONSTRAINT chk_order_items_qty_positive CHECK (quantity > 0),
    CONSTRAINT chk_order_items_line_total CHECK (line_total = unit_price * quantity)
);

CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_order_items_product ON order_items (product_id);

CREATE TABLE payments (
    id                  UUID            PRIMARY KEY,
    order_id            UUID            NOT NULL,
    payment_reference   VARCHAR(64)     NOT NULL,
    method              VARCHAR(32)     NOT NULL,
    status              VARCHAR(24)     NOT NULL,
    amount              NUMERIC(12, 2)  NOT NULL,
    currency            VARCHAR(3)      NOT NULL DEFAULT 'USD',
    card_last4          VARCHAR(4),
    failure_reason      VARCHAR(255),
    processed_at        TIMESTAMP WITH TIME ZONE,
    refunded_at         TIMESTAMP WITH TIME ZONE,
    created_at          TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at          TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT uk_payments_order UNIQUE (order_id),
    CONSTRAINT uk_payments_reference UNIQUE (payment_reference),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT,
    CONSTRAINT chk_payments_method CHECK (method IN ('CARD', 'BANK_TRANSFER', 'WALLET', 'SIMULATED_CARD')),
    CONSTRAINT chk_payments_status CHECK (status IN ('PENDING', 'AUTHORIZED', 'CAPTURED', 'FAILED', 'REFUNDED', 'VOIDED')),
    CONSTRAINT chk_payments_amount_non_negative CHECK (amount >= 0)
);

CREATE INDEX idx_payments_status ON payments (status);
