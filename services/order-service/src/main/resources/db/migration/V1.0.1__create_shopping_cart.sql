CREATE TABLE IF NOT EXISTS shopping_cart_item (
    party_id UUID NOT NULL REFERENCES party(party_id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES product(product_id) ON DELETE CASCADE,
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 10000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (party_id, product_id)
);
CREATE INDEX IF NOT EXISTS idx_shopping_cart_party ON shopping_cart_item(party_id);
