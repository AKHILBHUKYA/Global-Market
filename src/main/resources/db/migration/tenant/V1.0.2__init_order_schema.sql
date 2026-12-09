-- Order Schema Initialization
CREATE TABLE order_header (
    order_id UUID PRIMARY KEY,
    order_type VARCHAR(20) NOT NULL,
    party_id UUID NOT NULL REFERENCES party(party_id),
    status_id VARCHAR(20) NOT NULL,
    currency_uom_id VARCHAR(10) NOT NULL,
    grand_total DECIMAL(18, 4),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_item (
    order_item_id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_header(order_id),
    product_id UUID NOT NULL REFERENCES product(product_id),
    quantity DECIMAL(18, 4) NOT NULL,
    unit_price DECIMAL(18, 4) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_adjustment (
    order_adjustment_id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_header(order_id),
    order_adjustment_type_id VARCHAR(20) NOT NULL,
    amount DECIMAL(18, 4) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_order_party ON order_header(party_id);
CREATE INDEX idx_order_item_order ON order_item(order_id);
