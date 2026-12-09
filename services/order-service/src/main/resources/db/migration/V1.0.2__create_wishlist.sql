CREATE TABLE buyer_wishlist_item (
    party_id UUID NOT NULL REFERENCES party(party_id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES product(product_id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (party_id, product_id)
);
CREATE INDEX idx_buyer_wishlist_product ON buyer_wishlist_item(product_id);
