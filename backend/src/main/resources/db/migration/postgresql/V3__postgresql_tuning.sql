-- PostgreSQL-specific performance indexes (executed only on PostgreSQL vendor)

-- Partial index for active catalog storefront lookups
CREATE INDEX IF NOT EXISTS idx_products_active_only_created
    ON products (created_at DESC)
    WHERE status = 'ACTIVE';

-- Partial index for low-stock alert scans in admin console
CREATE INDEX IF NOT EXISTS idx_inventory_reorder_alerts
    ON inventory (available_quantity, product_id)
    WHERE available_quantity <= reorder_threshold;

-- Functional index for case-insensitive product name searches
CREATE INDEX IF NOT EXISTS idx_products_name_lower
    ON products (LOWER(name));

-- Partial index for active open orders requiring fulfillment
CREATE INDEX IF NOT EXISTS idx_orders_open_fulfillment
    ON orders (status, created_at ASC)
    WHERE status IN ('CONFIRMED', 'PROCESSING');
