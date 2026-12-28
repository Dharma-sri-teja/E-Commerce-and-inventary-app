-- Kestrel Commerce Platform - Original Catalog Seed (V2)
-- Populates categories, products, initial inventory records, and opening ledger entries.

-- Categories
INSERT INTO categories (id, name, slug, description, active, created_at, updated_at) VALUES
('11111111-1111-4111-8111-111111111101', 'Desk & Workspace', 'desk-workspace', 'Precision-crafted tools, stands, and modular organizers designed for calm, focused desks.', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-4111-8111-111111111102', 'Audio & Studio', 'audio-studio', 'Clean monitoring gear, acoustic accessories, and everyday listening essentials.', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-4111-8111-111111111103', 'Lighting & Power', 'lighting-power', 'Task lamps, braided charging cables, and compact desktop power hubs.', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-4111-8111-111111111104', 'Carry & Travel', 'carry-travel', 'Weather-resistant packs, sleeves, and minimalist transit pouches for daily carry.', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-4111-8111-111111111105', 'Brew & Kitchen', 'brew-kitchen', 'Weighted pour-over vessels, thermal tumblers, and countertop coffee instruments.', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Products
INSERT INTO products (id, sku, name, slug, description, price, currency, category_id, image_url, status, version, created_at, updated_at) VALUES
('22222222-2222-4222-8222-222222222101', 'KST-DSK-001', 'Walnut Riser Desk Shelf', 'walnut-riser-desk-shelf', 'Solid kiln-dried walnut monitor shelf with matte steel legs and tucked cable pass-through for dual-display setups.', 189.00, 'USD', '11111111-1111-4111-8111-111111111101', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222102', 'KST-DSK-002', 'Anodized Aluminum Laptop Stand', 'anodized-aluminum-laptop-stand', 'Bead-blasted aluminum riser angled at 16 degrees with micro-silicone contact pads for thermal airflow.', 74.00, 'USD', '11111111-1111-4111-8111-111111111101', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222103', 'KST-DSK-003', 'Wool Felt Studio Desk Mat', 'wool-felt-studio-desk-mat', 'Extra-wide 900x400mm charcoal merino felt surface with anti-slip natural rubber backing.', 48.00, 'USD', '11111111-1111-4111-8111-111111111101', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222104', 'KST-DSK-004', 'Modular Magnetic Pen Tray', 'modular-magnetic-pen-tray', 'CNC-machined slate tray with interchangeable cork dividers for styluses, SD cards, and brass clips.', 36.00, 'USD', '11111111-1111-4111-8111-111111111101', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('22222222-2222-4222-8222-222222222201', 'KST-AUD-001', 'Meridian Open-Back Headphones', 'meridian-open-back-headphones', 'Reference-tuned 50mm planar magnetic headphones featuring breathable velour pads and detachable braided cable.', 279.00, 'USD', '11111111-1111-4111-8111-111111111102', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222202', 'KST-AUD-002', 'Compact Studio Condenser Mic', 'compact-studio-condenser-mic', 'Cardioid USB-C broadcast microphone with tactile mute ring, onboard gain wheel, and shock-mount base.', 129.00, 'USD', '11111111-1111-4111-8111-111111111102', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222203', 'KST-AUD-003', 'Field Wireless Earbuds', 'field-wireless-earbuds', 'Balanced dual-driver earbuds with adaptive noise attenuation and 34-hour matte pebble charging case.', 149.00, 'USD', '11111111-1111-4111-8111-111111111102', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('22222222-2222-4222-8222-222222222301', 'KST-LGT-001', 'Arc Cantilever Task Lamp', 'arc-cantilever-task-lamp', 'High-CRI 97 asymmetric LED desk lamp with stepless warm-to-daylight dial and weighted cast iron foot.', 118.00, 'USD', '11111111-1111-4111-8111-111111111103', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222302', 'KST-LGT-002', '100W GaN Quad Power Dock', '100w-gan-quad-power-dock', 'Compact gallium nitride desktop hub supplying three USB-C PD ports and one USB-A port over a braided cord.', 84.00, 'USD', '11111111-1111-4111-8111-111111111103', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222303', 'KST-LGT-003', 'Braided Thunderbolt 4 Cable', 'braided-thunderbolt-4-cable', 'Two-meter linen-braided cable supporting 40Gbps data throughput, 8K display output, and 240W charging.', 39.00, 'USD', '11111111-1111-4111-8111-111111111103', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('22222222-2222-4222-8222-222222222401', 'KST-CRY-001', 'Drift 22L Commuter Pack', 'drift-22l-commuter-pack', 'Recycled ripstop weatherproof daypack with suspended 16-inch laptop vault and quick-access passport pocket.', 164.00, 'USD', '11111111-1111-4111-8111-111111111104', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222402', 'KST-CRY-002', 'Waxed Canvas Tech Folio', 'waxed-canvas-tech-folio', 'Clamshell organizer pouch with elastic cable loops, padded SSD bay, and corrosion-resistant brass zipper.', 58.00, 'USD', '11111111-1111-4111-8111-111111111104', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222403', 'KST-CRY-003', 'Slate Insulated Bottle 750ml', 'slate-insulated-bottle-750ml', 'Double-wall vacuum stainless steel bottle with powder-coated finish and leakproof stainless cap.', 42.00, 'USD', '11111111-1111-4111-8111-111111111104', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('22222222-2222-4222-8222-222222222501', 'KST-BRW-001', 'Precision Gooseneck Kettle', 'precision-gooseneck-kettle', 'Temperature-controlled 0.9L electric pour-over kettle with degree-accurate PID base and brew stopwatch.', 156.00, 'USD', '11111111-1111-4111-8111-111111111105', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('22222222-2222-4222-8222-222222222502', 'KST-BRW-002', 'Ceramic Pour-Over Carafe Set', 'ceramic-pour-over-carafe-set', 'Ribbed stoneware dripper paired with borosilicate server engineered for balanced thermal extraction.', 68.00, 'USD', '11111111-1111-4111-8111-111111111105', NULL, 'ACTIVE', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Inventory (includes a couple of intentionally low-stock items to showcase alerts in admin)
INSERT INTO inventory (id, product_id, available_quantity, reserved_quantity, reorder_threshold, warehouse_location, version, updated_at) VALUES
('33333333-3333-4333-8333-333333333101', '22222222-2222-4222-8222-222222222101', 24, 0, 8,  'A1-01', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333102', '22222222-2222-4222-8222-222222222102', 45, 0, 12, 'A1-02', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333103', '22222222-2222-4222-8222-222222222103', 60, 0, 15, 'A1-03', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333104', '22222222-2222-4222-8222-222222222104', 7,  0, 10, 'A1-04', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333201', '22222222-2222-4222-8222-222222222201', 12, 0, 6,  'B2-01', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333202', '22222222-2222-4222-8222-222222222202', 5,  0, 8,  'B2-02', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333203', '22222222-2222-4222-8222-222222222203', 32, 0, 10, 'B2-03', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333301', '22222222-2222-4222-8222-222222222301', 18, 0, 8,  'C1-01', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333302', '22222222-2222-4222-8222-222222222302', 40, 0, 12, 'C1-02', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333303', '22222222-2222-4222-8222-222222222303', 85, 0, 20, 'C1-03', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333401', '22222222-2222-4222-8222-222222222401', 16, 0, 6,  'D1-01', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333402', '22222222-2222-4222-8222-222222222402', 3,  0, 10, 'D1-02', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333403', '22222222-2222-4222-8222-222222222403', 52, 0, 15, 'D1-03', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333501', '22222222-2222-4222-8222-222222222501', 14, 0, 6,  'E2-01', 0, CURRENT_TIMESTAMP),
('33333333-3333-4333-8333-333333333502', '22222222-2222-4222-8222-222222222502', 28, 0, 10, 'E2-02', 0, CURRENT_TIMESTAMP);

-- Opening inventory ledger transactions
INSERT INTO inventory_transactions (id, inventory_id, product_id, transaction_type, quantity_delta, quantity_before, quantity_after, reference_type, reference_id, reason, performed_by, created_at) VALUES
('44444444-4444-4444-8444-444444444101', '33333333-3333-4333-8333-333333333101', '22222222-2222-4222-8222-222222222101', 'INITIAL_STOCK', 24, 0, 24, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444102', '33333333-3333-4333-8333-333333333102', '22222222-2222-4222-8222-222222222102', 'INITIAL_STOCK', 45, 0, 45, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444103', '33333333-3333-4333-8333-333333333103', '22222222-2222-4222-8222-222222222103', 'INITIAL_STOCK', 60, 0, 60, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444104', '33333333-3333-4333-8333-333333333104', '22222222-2222-4222-8222-222222222104', 'INITIAL_STOCK', 7,  0, 7,  'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444201', '33333333-3333-4333-8333-333333333201', '22222222-2222-4222-8222-222222222201', 'INITIAL_STOCK', 12, 0, 12, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444202', '33333333-3333-4333-8333-333333333202', '22222222-2222-4222-8222-222222222202', 'INITIAL_STOCK', 5,  0, 5,  'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444203', '33333333-3333-4333-8333-333333333203', '22222222-2222-4222-8222-222222222203', 'INITIAL_STOCK', 32, 0, 32, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444301', '33333333-3333-4333-8333-333333333301', '22222222-2222-4222-8222-222222222301', 'INITIAL_STOCK', 18, 0, 18, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444302', '33333333-3333-4333-8333-333333333302', '22222222-2222-4222-8222-222222222302', 'INITIAL_STOCK', 40, 0, 40, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444303', '33333333-3333-4333-8333-333333333303', '22222222-2222-4222-8222-222222222303', 'INITIAL_STOCK', 85, 0, 85, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444401', '33333333-3333-4333-8333-333333333401', '22222222-2222-4222-8222-222222222401', 'INITIAL_STOCK', 16, 0, 16, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444402', '33333333-3333-4333-8333-333333333402', '22222222-2222-4222-8222-222222222402', 'INITIAL_STOCK', 3,  0, 3,  'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444403', '33333333-3333-4333-8333-333333333403', '22222222-2222-4222-8222-222222222403', 'INITIAL_STOCK', 52, 0, 52, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444501', '33333333-3333-4333-8333-333333333501', '22222222-2222-4222-8222-222222222501', 'INITIAL_STOCK', 14, 0, 14, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP),
('44444444-4444-4444-8444-444444444502', '33333333-3333-4333-8333-333333333502', '22222222-2222-4222-8222-222222222502', 'INITIAL_STOCK', 28, 0, 28, 'SYSTEM', NULL, 'Opening catalog balance', NULL, CURRENT_TIMESTAMP);
