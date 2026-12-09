CREATE TABLE IF NOT EXISTS order_header (
    order_id UUID PRIMARY KEY,
    order_type VARCHAR(20) NOT NULL DEFAULT 'SALES',
    party_id UUID NOT NULL REFERENCES party(party_id),
    status_id VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    currency_uom_id VARCHAR(10) NOT NULL DEFAULT 'USD',
    grand_total DECIMAL(18,4) NOT NULL,
    idempotency_key VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS order_item (
    order_item_id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_header(order_id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES product(product_id),
    quantity DECIMAL(18,4) NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(18,4) NOT NULL CHECK (unit_price >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_order_party ON order_header(party_id);
CREATE INDEX IF NOT EXISTS idx_order_item_order ON order_item(order_id);

ALTER TABLE order_header ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(100);
CREATE UNIQUE INDEX IF NOT EXISTS uq_order_party_idempotency ON order_header(party_id, idempotency_key) WHERE idempotency_key IS NOT NULL;


